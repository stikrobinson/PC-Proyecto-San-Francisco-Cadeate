from django.urls import path

from .administracion import (
    UsuarioAdministracionDetalleView,
    UsuarioAdministracionListaView,
)

app_name = "usuarios_admin"

urlpatterns = [
    path("", UsuarioAdministracionListaView.as_view(), name="lista"),
    path(
        "<int:id_usuario>/", UsuarioAdministracionDetalleView.as_view(), name="detalle",
    ),
]
