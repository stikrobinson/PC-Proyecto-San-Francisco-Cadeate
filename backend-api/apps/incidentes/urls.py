from django.urls import path

from .views import CategoriaIncidenteListaView, IncidenteCreacionView

app_name = "incidentes"

urlpatterns = [
    path("categorias/", CategoriaIncidenteListaView.as_view(), name="categorias"),
    path("incidentes/", IncidenteCreacionView.as_view(), name="creacion"),
]
