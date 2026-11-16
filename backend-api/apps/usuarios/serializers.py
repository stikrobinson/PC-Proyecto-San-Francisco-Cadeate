from rest_framework import serializers

from .models import Usuario


class UsuarioRegistroSerializer(serializers.ModelSerializer):
    rol = serializers.StringRelatedField(read_only=True)

    class Meta:
        model = Usuario
        fields = (
            "id_usuario",
            "nombre_completo",
            "telefono",
            "codigo_comuna",
            "rol",
        )
        read_only_fields = ("id_usuario", "rol")
        extra_kwargs = {
            "codigo_comuna": {"write_only": True},
        }

    def create(self, validated_data):
        return Usuario.objects.create_user(**validated_data)
