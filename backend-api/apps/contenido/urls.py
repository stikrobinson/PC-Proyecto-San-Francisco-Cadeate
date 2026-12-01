from django.urls import path

from .views import (
    ContenidoAdministracionDetalleView,
    ContenidoAdministracionListaView,
    ContenidoDetalleView,
    ContenidoListaView,
)

app_name = "contenido"

urlpatterns = [
    path("contenido-preventivo/", ContenidoListaView.as_view(), name="lista"),
    path(
        "contenido-preventivo/<int:id_contenido>/", ContenidoDetalleView.as_view(),
        name="detalle",
    ),
    path(
        "admin/contenido-preventivo/",
        ContenidoAdministracionListaView.as_view(),
        name="admin-lista",
    ),
    path(
        "admin/contenido-preventivo/<int:id_contenido>/",
        ContenidoAdministracionDetalleView.as_view(),
        name="admin-detalle",
    ),
]
