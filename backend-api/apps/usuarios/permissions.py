from rest_framework.permissions import BasePermission

from .models import Rol


class EsAdministrador(BasePermission):
    message = "Esta operación requiere el rol Administrador."

    def has_permission(self, request, view):
        usuario = request.user
        return (
            usuario.is_authenticated
            and usuario.is_active
            and usuario.rol.nombre_rol == Rol.ADMINISTRADOR
        )
