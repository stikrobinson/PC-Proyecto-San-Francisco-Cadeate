from rest_framework import serializers

from .models import CategoriaIncidente


class CategoriaIncidenteSerializer(serializers.ModelSerializer):
    class Meta:
        model = CategoriaIncidente
        fields = ("id_categoria", "nombre", "descripcion")
        read_only_fields = fields
