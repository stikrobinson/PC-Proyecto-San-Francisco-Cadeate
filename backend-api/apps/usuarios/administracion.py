from django.contrib.auth import password_validation
from django.core.exceptions import ValidationError as DjangoValidationError
from django.db import transaction
from django.http import Http404
from rest_framework import generics, serializers
from rest_framework.exceptions import PermissionDenied
from rest_framework.pagination import PageNumberPagination

from .models import Rol, Usuario
from .permissions import EsAdministrador


class UsuarioAdministracionSerializer(serializers.ModelSerializer):
    rol = serializers.SlugRelatedField(
        slug_field="nombre_rol",
        queryset=Rol.objects.filter(
            nombre_rol__in=(Rol.CIUDADANO, Rol.COMITE, Rol.ADMINISTRADOR),
        ),
        required=False,
    )
    activo = serializers.BooleanField(source="is_active", required=False)
    password = serializers.CharField(
        max_length=128, write_only=True, required=False, trim_whitespace=False,
    )

    class Meta:
        model = Usuario
        fields = (
            "id_usuario", "nombre_completo", "telefono", "rol", "activo", "password",
        )
        read_only_fields = ("id_usuario", "nombre_completo", "telefono")

    def validate(self, attrs):
        usuario = self.instance
        rol = attrs.get("rol", usuario.rol)
        activo = attrs.get("is_active", usuario.is_active)
        password = attrs.get("password")
        if not attrs:
            raise serializers.ValidationError(
                "Indica el rol, el acceso o la contraseña.",
            )
        if rol.nombre_rol == Rol.CIUDADANO:
            if password is not None:
                raise serializers.ValidationError(
                    {"password": "El acceso de Ciudadano usa el código de comuna."},
                )
        elif not password and (
            rol.pk != usuario.rol_id
            or (activo and not usuario.has_usable_password())
        ):
            raise serializers.ValidationError(
                {"password": "Define una contraseña personal para este rol."},
            )
        if password is not None:
            try:
                password_validation.validate_password(password, user=usuario)
            except DjangoValidationError as error:
                raise serializers.ValidationError(
                    {"password": error.messages},
                ) from error
        return attrs

    def update(self, usuario, validated_data):
        password = validated_data.pop("password", None)
        rol = validated_data.get("rol", usuario.rol)
        activo = validated_data.get("is_active", usuario.is_active)
        if rol.pk != usuario.rol_id or activo != usuario.is_active:
            usuario.version_sesion += 1
        if password is not None:
            usuario.set_password(password)
        elif rol.pk != usuario.rol_id and rol.nombre_rol == Rol.CIUDADANO:
            usuario.set_unusable_password()
        return super().update(usuario, validated_data)


class UsuarioPaginacion(PageNumberPagination):
    page_size = 20


class UsuarioAdministracionListaView(generics.ListAPIView):
    permission_classes = [EsAdministrador]
    serializer_class = UsuarioAdministracionSerializer
    pagination_class = UsuarioPaginacion
    queryset = Usuario.objects.select_related("rol").order_by("nombre_completo", "pk")


class UsuarioAdministracionDetalleView(generics.RetrieveUpdateAPIView):
    permission_classes = [EsAdministrador]
    serializer_class = UsuarioAdministracionSerializer
    queryset = Usuario.objects.select_related("rol")
    lookup_url_kwarg = "id_usuario"
    http_method_names = ["get", "patch", "head", "options"]

    @transaction.atomic
    def patch(self, request, *args, **kwargs):
        return super().patch(request, *args, **kwargs)

    def get_object(self):
        if self.request.method != "PATCH":
            return super().get_object()

        actor_id = self.request.user.pk
        usuario_id = self.kwargs["id_usuario"]
        cuentas = Usuario.objects.select_for_update().filter(
            pk__in=(actor_id, usuario_id),
        ).order_by("pk")
        cuentas = {usuario.pk: usuario for usuario in cuentas}
        actor = cuentas.get(actor_id)
        if not (
            actor and actor.is_active and actor.rol.nombre_rol == Rol.ADMINISTRADOR
        ):
            raise PermissionDenied(EsAdministrador.message)
        if actor_id == usuario_id:
            raise PermissionDenied("No puedes cambiar tu propia cuenta desde esta API.")

        usuario = cuentas.get(usuario_id)
        if usuario is None:
            raise Http404
        if usuario.is_staff or usuario.is_superuser:
            raise PermissionDenied("Esta cuenta se administra desde Django Admin.")
        return usuario
