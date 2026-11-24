from django.conf import settings
from django.contrib.auth.hashers import check_password
from django.utils.crypto import constant_time_compare
from rest_framework import serializers
from rest_framework.exceptions import AuthenticationFailed

from .models import Rol, Usuario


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


class UsuarioPerfilSerializer(serializers.ModelSerializer):
    rol = serializers.StringRelatedField()

    class Meta:
        model = Usuario
        fields = ("id_usuario", "nombre_completo", "telefono", "rol")
        read_only_fields = fields


class InicioSesionSerializer(serializers.Serializer):
    telefono = serializers.CharField(max_length=15)
    codigo_comuna = serializers.CharField(max_length=20, write_only=True)
    password = serializers.CharField(
        max_length=128, required=False, trim_whitespace=False, write_only=True
    )

    def validate(self, attrs):
        usuario = (
            Usuario.objects.select_related("rol")
            .filter(telefono=attrs["telefono"], is_active=True)
            .first()
        )
        password = attrs.get("password", "")
        credencial = usuario.password if usuario else "!"
        password_valida = check_password(password, credencial)
        codigo = settings.CODIGO_COMUNA
        if (
            not usuario
            or not codigo
            or not constant_time_compare(attrs["codigo_comuna"], codigo)
            or (usuario.rol.nombre_rol != Rol.CIUDADANO and not password_valida)
            or (usuario.has_usable_password() and not password_valida)
        ):
            raise AuthenticationFailed("Las credenciales son inválidas.")

        attrs["usuario"] = usuario
        return attrs
