from django.urls import path

from .views import CategoriaIncidenteListaView

app_name = "incidentes"

urlpatterns = [
    path("categorias/", CategoriaIncidenteListaView.as_view(), name="categorias"),
]
