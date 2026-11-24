from rest_framework import serializers, status
from rest_framework.exceptions import APIException

from .models import CategoriaIncidente, Incidente


class CategoriaIncidenteSerializer(serializers.ModelSerializer):
    class Meta:
        model = CategoriaIncidente
        fields = ("id_categoria", "nombre", "descripcion")
        read_only_fields = fields


class UUIDIncidenteEnUso(APIException):
    status_code = status.HTTP_409_CONFLICT
    default_detail = "Ya existe un incidente con ese UUID."
    default_code = "uuid_incidente_en_uso"


class IncidenteCreacionSerializer(serializers.ModelSerializer):
    id_incidente = serializers.UUIDField()
    id_categoria = serializers.PrimaryKeyRelatedField(
        source="categoria",
        queryset=CategoriaIncidente.objects.all(),
    )

    class Meta:
        model = Incidente
        fields = ("id_incidente", "id_categoria", "descripcion", "fecha_hora")
        read_only_fields = ("fecha_hora",)

    def create(self, validated_data):
        id_incidente = validated_data.pop("id_incidente")
        incidente, creado = Incidente.objects.get_or_create(
            pk=id_incidente,
            defaults=validated_data,
        )
        if not creado:
            raise UUIDIncidenteEnUso()
        return incidente
