from django.db import transaction
from django.db.models.deletion import ProtectedError
from rest_framework import generics, serializers, status
from rest_framework.exceptions import APIException

from apps.usuarios.permissions import EsAdministrador

from .models import CategoriaIncidente


class CategoriaAdministracionSerializer(serializers.ModelSerializer):
    class Meta:
        model = CategoriaIncidente
        fields = ("id_categoria", "nombre", "descripcion", "activa")
        read_only_fields = ("id_categoria",)


class CategoriaEnUso(APIException):
    status_code = status.HTTP_409_CONFLICT
    default_detail = "Esta categoría tiene incidentes asociados. Puedes desactivarla."
    default_code = "categoria_en_uso"


class CategoriaAdministracionListaView(generics.ListCreateAPIView):
    permission_classes = [EsAdministrador]
    serializer_class = CategoriaAdministracionSerializer
    queryset = CategoriaIncidente.objects.all()


class CategoriaAdministracionDetalleView(generics.RetrieveUpdateDestroyAPIView):
    permission_classes = [EsAdministrador]
    serializer_class = CategoriaAdministracionSerializer
    queryset = CategoriaIncidente.objects.all()
    lookup_field = "id_categoria"

    def get_queryset(self):
        queryset = super().get_queryset()
        if self.request.method in ("PUT", "PATCH", "DELETE"):
            return queryset.select_for_update()
        return queryset

    @transaction.atomic
    def update(self, request, *args, **kwargs):
        return super().update(request, *args, **kwargs)

    @transaction.atomic
    def delete(self, request, *args, **kwargs):
        return super().delete(request, *args, **kwargs)

    def perform_destroy(self, instance):
        try:
            instance.delete()
        except ProtectedError as error:
            raise CategoriaEnUso() from error
