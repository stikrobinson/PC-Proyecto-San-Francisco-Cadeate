import re

from django.conf import settings
from django.contrib.auth.hashers import check_password
from django.db import IntegrityError, transaction
from django.utils.crypto import constant_time_compare
from rest_framework import serializers
from rest_framework.exceptions import AuthenticationFailed

from .models import Rol, Usuario

TELEFONO_EC = re.compile(r"(?:0|\+593)(9[0-9]{8}|[2-7][0-9]{7})")


def variantes_telefono(telefono):
    coincidencia = TELEFONO_EC.fullmatch(telefono)
    if coincidencia is None:
        return (telefono,)
    numero = coincidencia.group(1)
    return (f"0{numero}", f"+593{numero}")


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

    def validate_telefono(self, telefono):
        variantes = variantes_telefono(telefono)
        if len(variantes) == 1:
            raise serializers.ValidationError("Ingresa un teléfono ecuatoriano válido.")
        if Usuario.objects.filter(telefono__in=variantes).exists():
            raise serializers.ValidationError("Este teléfono ya está registrado.")
        return variantes[0]

    def validate_codigo_comuna(self, codigo):
        configurado = settings.CODIGO_COMUNA
        if not configurado:
            raise serializers.ValidationError("Contacta al administrador de la comuna.")
        if not constant_time_compare(codigo, configurado):
            raise serializers.ValidationError("El código de comuna no es válido.")
        return codigo

    def create(self, validated_data):
        try:
            with transaction.atomic():
                return Usuario.objects.create_user(**validated_data)
        except IntegrityError as error:
            if not Usuario.objects.filter(telefono=validated_data["telefono"]).exists():
                raise
            raise serializers.ValidationError(
                {"telefono": "Este teléfono ya está registrado."},
            ) from error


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
        telefono = attrs["telefono"]
        usuarios = Usuario.objects.select_related("rol")
        usuario = usuarios.filter(telefono=telefono).first()
        if usuario is None:
            usuario = usuarios.filter(telefono__in=variantes_telefono(telefono)).first()
        password = attrs.get("password", "")
        credencial = usuario.password if usuario else "!"
        password_valida = check_password(password, credencial)
        codigo = settings.CODIGO_COMUNA
        if (
            not usuario
            or not usuario.is_active
            or not codigo
            or not constant_time_compare(attrs["codigo_comuna"], codigo)
            or (usuario.rol.nombre_rol != Rol.CIUDADANO and not password_valida)
            or (usuario.has_usable_password() and not password_valida)
        ):
            raise AuthenticationFailed("Las credenciales son inválidas.")

        attrs["usuario"] = usuario
        return attrs
