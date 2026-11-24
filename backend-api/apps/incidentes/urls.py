from django.urls import path

from .views import (
    CategoriaIncidenteListaView,
    IncidenteComunidadView,
    IncidenteDetalleView,
    IncidenteFotoView,
    IncidentePendienteListaView,
    IncidentePropioListaView,
)

app_name = "incidentes"

urlpatterns = [
    path("categorias/", CategoriaIncidenteListaView.as_view(), name="categorias"),
    path("incidentes/", IncidenteComunidadView.as_view(), name="comunidad"),
    path("incidentes/mios/", IncidentePropioListaView.as_view(), name="mios"),
    path(
        "incidentes/pendientes/",
        IncidentePendienteListaView.as_view(),
        name="pendientes",
    ),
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
