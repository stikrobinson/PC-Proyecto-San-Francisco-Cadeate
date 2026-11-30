from django.core import signing
from django.utils.crypto import constant_time_compare
from rest_framework.authentication import BaseAuthentication, get_authorization_header
from rest_framework.exceptions import AuthenticationFailed

from .models import Usuario

SESION_DURACION_SEGUNDOS = 30 * 24 * 60 * 60
_SALT = "cadeate.usuarios.sesion"


def emitir_sesion(usuario):
    return signing.dumps(
        {
            "usuario": usuario.pk,
            "rol": usuario.rol_id,
            "version": usuario.version_sesion,
            "credencial": usuario.get_session_auth_hash(),
        },
        salt=_SALT,
    )


class AutenticacionSesion(BaseAuthentication):
    def authenticate_header(self, request):
        return "Bearer"

    def authenticate(self, request):
        encabezado = get_authorization_header(request).split()
        if not encabezado or encabezado[0].lower() != b"bearer":
            return None

        error = AuthenticationFailed("La sesión es inválida o ha expirado.")
        if len(encabezado) != 2:
            raise error

        try:
            datos = signing.loads(
                encabezado[1].decode("ascii"),
                salt=_SALT,
                max_age=SESION_DURACION_SEGUNDOS,
            )
        except (UnicodeDecodeError, signing.BadSignature) as exc:
            raise error from exc

        usuario = (
            Usuario.objects.select_related("rol")
            .filter(
                pk=datos["usuario"],
                is_active=True,
                rol_id=datos["rol"],
                version_sesion=datos.get("version", 0),
            )
            .first()
        )
        if usuario is None or not constant_time_compare(
            datos["credencial"], usuario.get_session_auth_hash()
        ):
            raise error

        return usuario, None
