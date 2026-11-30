from django.conf import settings
from django.db.models import F, Q
from django.http import FileResponse, Http404
from django.shortcuts import get_object_or_404
from django.urls import reverse
from rest_framework import generics, status
from rest_framework.pagination import PageNumberPagination
from rest_framework.parsers import JSONParser, MultiPartParser
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import CategoriaIncidente, Incidente, IncidenteAuditoria
from .permissions import EsComite, es_comite
from .serializers import (
    CategoriaIncidenteSerializer,
    IncidenteComunitarioSerializer,
    IncidenteCreacionSerializer,
    IncidenteDetallePrivadoSerializer,
    IncidenteFiltrosSerializer,
    IncidenteModeracionSerializer,
    IncidenteNotificacionSerializer,
    IncidentePropioSerializer,
    IncidenteRecepcionSerializer,
)
from .services import moderar_incidente, registrar_incidente

ESTADOS_COMUNITARIOS = (Incidente.Estado.VALIDADO, Incidente.Estado.ATENDIDO)


class CategoriaIncidenteListaView(generics.ListAPIView):
    queryset = CategoriaIncidente.objects.filter(activa=True)
    serializer_class = CategoriaIncidenteSerializer
    pagination_class = None


class IncidentePaginacion(PageNumberPagination):
    page_size = 20
    page_size_query_param = "page_size"
    max_page_size = 100


class IncidentePropioListaView(generics.ListAPIView):
    serializer_class = IncidentePropioSerializer
    pagination_class = IncidentePaginacion

    def get_queryset(self):
        return Incidente.objects.select_related("categoria").filter(
            creador=self.request.user,
        )


class IncidenteComunidadView(generics.ListCreateAPIView):
    parser_classes = [MultiPartParser]
    pagination_class = IncidentePaginacion

    def get_serializer_class(self):
        if self.request.method == "POST":
            return IncidenteCreacionSerializer
        return IncidenteComunitarioSerializer

    def get_queryset(self):
        filtros = IncidenteFiltrosSerializer(data=self.request.query_params)
        filtros.is_valid(raise_exception=True)
        return (
            Incidente.objects.select_related("categoria")
            .filter(estado__in=ESTADOS_COMUNITARIOS, **filtros.validated_data)
            .defer("ubicacion", "foto_ruta", "descripcion")
        )

    def create(self, request, *args, **kwargs):
        serializer = self.get_serializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        incidente, creado = registrar_incidente(
            creador=request.user, **serializer.validated_data
        )
        return Response(
            IncidentePropioSerializer(incidente).data,
            status=status.HTTP_201_CREATED if creado else status.HTTP_200_OK,
            headers={
                "Location": reverse("incidentes:recepcion", args=[incidente.pk]),
                "Cache-Control": "private, no-store",
            },
        )


class IncidenteRecepcionView(generics.RetrieveAPIView):
    lookup_field = "id_incidente"
    serializer_class = IncidenteRecepcionSerializer

    def get_queryset(self):
        return Incidente.objects.filter(creador=self.request.user).only(
            "id_incidente", "fecha_hora", "estado",
        )

    def retrieve(self, request, *args, **kwargs):
        respuesta = super().retrieve(request, *args, **kwargs)
        respuesta["Cache-Control"] = "private, no-store"
        return respuesta


class IncidenteNotificacionesView(generics.ListAPIView):
    serializer_class = IncidenteNotificacionSerializer
    pagination_class = IncidentePaginacion

    def get_queryset(self):
        if not settings.INCIDENTE_NOTIFICACIONES:
            return IncidenteAuditoria.objects.none()
        return (
            IncidenteAuditoria.objects.filter(incidente__creador=self.request.user)
            .exclude(estado_anterior=F("estado_nuevo"))
            .defer("actor", "gravedad_anterior", "gravedad_nueva")
            .order_by("-fecha_hora", "-pk")
        )

    def list(self, request, *args, **kwargs):
        respuesta = super().list(request, *args, **kwargs)
        respuesta["Cache-Control"] = "private, no-store"
        return respuesta


class IncidenteDetalleView(generics.RetrieveAPIView):
    lookup_field = "id_incidente"
    serializer_class = IncidenteComunitarioSerializer

    def get_queryset(self):
        incidentes = Incidente.objects.select_related("categoria")
        usuario = self.request.user
        if es_comite(usuario):
            return incidentes
        return incidentes.filter(
            Q(creador=usuario) | Q(estado__in=ESTADOS_COMUNITARIOS)
        )

    def retrieve(self, request, *args, **kwargs):
        incidente = self.get_object()
        if es_comite(request.user) or incidente.creador_id == request.user.pk:
            serializer = IncidenteDetallePrivadoSerializer(incidente)
        else:
            serializer = self.get_serializer(incidente)
        return Response(serializer.data, headers={"Cache-Control": "private, no-store"})


class IncidenteFotoView(APIView):
    def get(self, request, id_incidente):
        incidentes = Incidente.objects.only("foto_ruta")
        if not es_comite(request.user):
            incidentes = incidentes.filter(creador=request.user)
        incidente = get_object_or_404(incidentes, pk=id_incidente)
        foto = incidente.foto_ruta
        if not foto:
            raise Http404

        extension = foto.name.rsplit(".", 1)[-1]
        tipo = {"jpg": "image/jpeg", "png": "image/png"}.get(extension)
        if tipo is None:
            raise Http404

        try:
            archivo = foto.storage.open(foto.name, "rb")
        except FileNotFoundError as error:
            raise Http404 from error

        return FileResponse(
            archivo,
            content_type=tipo,
            filename=f"incidente-{incidente.pk}.{extension}",
            headers={"Cache-Control": "private, no-store"},
        )


class IncidentePendienteListaView(generics.ListAPIView):
    permission_classes = [EsComite]
    serializer_class = IncidenteComunitarioSerializer
    pagination_class = IncidentePaginacion
    queryset = (
        Incidente.objects.filter(estado=Incidente.Estado.RECIBIDO)
        .select_related("categoria")
        .defer("ubicacion", "foto_ruta", "descripcion")
    )


class IncidenteModeracionView(APIView):
    permission_classes = [EsComite]
    parser_classes = [JSONParser]

    def patch(self, request, id_incidente):
        serializer = IncidenteModeracionSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        incidente = moderar_incidente(
            id_incidente=id_incidente, actor=request.user, **serializer.validated_data,
        )
        return Response(
            IncidenteDetallePrivadoSerializer(incidente).data,
            headers={"Cache-Control": "private, no-store"},
        )
