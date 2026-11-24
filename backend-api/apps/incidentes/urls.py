from django.urls import path

from .views import (
    CategoriaIncidenteListaView,
    IncidenteComunidadView,
    IncidentePropioListaView,
)

app_name = "incidentes"

urlpatterns = [
    path("categorias/", CategoriaIncidenteListaView.as_view(), name="categorias"),
    path("incidentes/", IncidenteComunidadView.as_view(), name="comunidad"),
    path("incidentes/mios/", IncidentePropioListaView.as_view(), name="mios"),
]
