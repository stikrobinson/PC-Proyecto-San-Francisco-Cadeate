from django.urls import path

from .views import (
    ContenidoAdministracionDetalleView,
    ContenidoAdministracionListaView,
)

app_name = "contenido"

urlpatterns = [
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
