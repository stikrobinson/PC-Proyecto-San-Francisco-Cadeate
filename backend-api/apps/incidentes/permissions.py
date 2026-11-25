from rest_framework.permissions import BasePermission

from apps.usuarios.models import Rol


def es_comite(usuario):
    return usuario.is_authenticated and usuario.rol.nombre_rol == Rol.COMITE


class EsComite(BasePermission):
    message = "Esta operación requiere el rol Comité."

    def has_permission(self, request, view):
        return es_comite(request.user)
