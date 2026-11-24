from rest_framework import generics, status
from rest_framework.pagination import PageNumberPagination
from rest_framework.parsers import MultiPartParser
from rest_framework.response import Response

from .models import CategoriaIncidente, Incidente
from .serializers import (
    CategoriaIncidenteSerializer,
    IncidenteComunitarioSerializer,
    IncidenteCreacionSerializer,
    IncidenteFiltrosSerializer,
    IncidentePropioSerializer,
)
from .services import registrar_incidente


class CategoriaIncidenteListaView(generics.ListAPIView):
    queryset = CategoriaIncidente.objects.all()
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
        return Incidente.objects.filter(creador=self.request.user)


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
        return Incidente.objects.filter(
            estado__in=(Incidente.Estado.VALIDADO, Incidente.Estado.ATENDIDO),
            **filtros.validated_data,
        ).defer("ubicacion", "foto_ruta", "descripcion")

    def create(self, request, *args, **kwargs):
        serializer = self.get_serializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        incidente, creado = registrar_incidente(
            creador=request.user, **serializer.validated_data
        )
        return Response(
            IncidentePropioSerializer(incidente).data,
            status=status.HTTP_201_CREATED if creado else status.HTTP_200_OK,
        )
