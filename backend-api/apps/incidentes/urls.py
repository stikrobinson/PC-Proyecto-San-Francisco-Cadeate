from django.urls import path

from .views import (
    CategoriaIncidenteListaView,
    IncidenteComunidadView,
    IncidenteDetalleView,
    IncidenteFotoView,
    IncidentePropioListaView,
)

app_name = "incidentes"

urlpatterns = [
    path("categorias/", CategoriaIncidenteListaView.as_view(), name="categorias"),
    path("incidentes/", IncidenteComunidadView.as_view(), name="comunidad"),
    path("incidentes/mios/", IncidentePropioListaView.as_view(), name="mios"),
    path(
        "incidentes/<uuid:id_incidente>/",
        IncidenteDetalleView.as_view(),
        name="detalle",
    ),
    path(
        "incidentes/<uuid:id_incidente>/foto/",
        IncidenteFotoView.as_view(),
        name="foto",
    ),
]
