from rest_framework import serializers

from .models import ContenidoPreventivo


class ContenidoAdministracionSerializer(serializers.ModelSerializer):
    contenido = serializers.CharField(max_length=20000)

    class Meta:
        model = ContenidoPreventivo
        fields = (
            "id_contenido",
            "titulo",
            "contenido",
            "fecha_publicacion",
            "emoji",
            "activa",
        )
        read_only_fields = ("id_contenido", "fecha_publicacion")


class ContenidoConsultaSerializer(ContenidoAdministracionSerializer):
    contenido = serializers.CharField(read_only=True)

    class Meta(ContenidoAdministracionSerializer.Meta):
        fields = ("id_contenido", "titulo", "contenido", "fecha_publicacion", "emoji")
        read_only_fields = fields
