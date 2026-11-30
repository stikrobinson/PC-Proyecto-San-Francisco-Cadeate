from math import isfinite

from django.urls import reverse
from rest_framework import serializers

from .fotos import validar_foto
from .models import CategoriaIncidente, Incidente, IncidenteAuditoria


class CategoriaIncidenteSerializer(serializers.ModelSerializer):
    class Meta:
        model = CategoriaIncidente
        fields = ("id_categoria", "nombre", "descripcion")
        read_only_fields = fields


class CoordenadaField(serializers.FloatField):
    def to_internal_value(self, data):
        valor = super().to_internal_value(data)
        if not isfinite(valor):
            raise serializers.ValidationError("Ingresa una coordenada finita.")
        return valor


class IncidenteCreacionSerializer(serializers.Serializer):
    id_incidente = serializers.UUIDField()
    id_categoria = serializers.PrimaryKeyRelatedField(
        source="categoria",
        queryset=CategoriaIncidente.objects.all(),
    )
    descripcion = serializers.CharField(
        required=False, allow_blank=True, allow_null=True,
    )
    gravedad = serializers.ChoiceField(
        choices=Incidente.Gravedad.choices,
        default=Incidente.Gravedad.BAJO,
    )
    afecta_vulnerables = serializers.BooleanField(default=False)
    latitud = CoordenadaField(min_value=-90, max_value=90)
    longitud = CoordenadaField(min_value=-180, max_value=180)
    foto = serializers.FileField()

    def validate_foto(self, foto):
        return validar_foto(foto)


class IncidenteComunitarioSerializer(serializers.ModelSerializer):
    id_categoria = serializers.IntegerField(source="categoria_id", read_only=True)

    class Meta:
        model = Incidente
        fields = (
            "id_incidente",
            "id_categoria",
            "fecha_hora",
            "gravedad",
            "afecta_vulnerables",
            "estado",
        )
        read_only_fields = fields


class IncidenteRecepcionSerializer(serializers.ModelSerializer):
    class Meta:
        model = Incidente
        fields = ("id_incidente", "fecha_hora", "estado")
        read_only_fields = fields


class IncidenteNotificacionSerializer(serializers.ModelSerializer):
    id_incidente = serializers.UUIDField(source="incidente_id", read_only=True)

    class Meta:
        model = IncidenteAuditoria
        fields = ("id", "id_incidente", "estado_anterior", "estado_nuevo", "fecha_hora")
        read_only_fields = fields


class IncidentePropioSerializer(IncidenteComunitarioSerializer):
    latitud = serializers.FloatField(
        source="ubicacion.y", read_only=True, allow_null=True,
    )
    longitud = serializers.FloatField(
        source="ubicacion.x", read_only=True, allow_null=True,
    )
    tiene_foto = serializers.SerializerMethodField()

    class Meta(IncidenteComunitarioSerializer.Meta):
        fields = (
            *IncidenteComunitarioSerializer.Meta.fields,
            "descripcion",
            "latitud",
            "longitud",
            "tiene_foto",
        )
        read_only_fields = fields

    def get_tiene_foto(self, incidente):
        return bool(incidente.foto_ruta)


class IncidenteFiltrosSerializer(serializers.Serializer):
    id_categoria = serializers.IntegerField(
        source="categoria_id", min_value=1, max_value=2_147_483_647, required=False
    )
    gravedad = serializers.ChoiceField(
        choices=Incidente.Gravedad.choices, required=False,
    )
    estado = serializers.ChoiceField(choices=Incidente.Estado.choices, required=False)


class IncidenteDetalleComunitarioSerializer(IncidenteComunitarioSerializer):
    categoria_nombre = serializers.CharField(source="categoria.nombre", read_only=True)

    class Meta(IncidenteComunitarioSerializer.Meta):
        fields = (*IncidenteComunitarioSerializer.Meta.fields, "categoria_nombre")
        read_only_fields = fields


class IncidenteDetallePrivadoSerializer(IncidentePropioSerializer):
    categoria_nombre = serializers.CharField(source="categoria.nombre", read_only=True)
    foto_url = serializers.SerializerMethodField()

    class Meta(IncidentePropioSerializer.Meta):
        fields = (
            *IncidentePropioSerializer.Meta.fields,
            "categoria_nombre",
            "foto_url",
        )
        read_only_fields = fields

    def get_foto_url(self, incidente):
        if incidente.foto_ruta:
            return reverse("incidentes:foto", kwargs={"id_incidente": incidente.pk})
        return None


class IncidenteModeracionSerializer(serializers.Serializer):
    estado = serializers.ChoiceField(
        choices=(
            Incidente.Estado.VALIDADO,
            Incidente.Estado.RECHAZADO,
            Incidente.Estado.ATENDIDO,
        ),
        required=False,
    )
    gravedad = serializers.ChoiceField(
        choices=Incidente.Gravedad.choices,
        required=False,
    )

    def validate(self, attrs):
        if not attrs:
            raise serializers.ValidationError("Indica el estado o la gravedad.")
        return attrs
