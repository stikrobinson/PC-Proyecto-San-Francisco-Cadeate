from apps.usuarios.models import Rol


def es_comite(usuario):
    return usuario.is_authenticated and usuario.rol.nombre_rol == Rol.COMITE
