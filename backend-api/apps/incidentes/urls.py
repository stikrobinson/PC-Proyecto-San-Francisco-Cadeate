from django.urls import path

from .admin_categorias import (
    CategoriaAdministracionDetalleView,
    CategoriaAdministracionListaView,
)
from .views import (
    CategoriaIncidenteListaView,
    IncidenteComunidadView,
    IncidenteDetalleView,
    IncidenteFotoView,
    IncidenteModeracionView,
    IncidenteNotificacionesView,
    IncidentePendienteListaView,
    IncidentePropioListaView,
    IncidenteRecepcionView,
)

app_name = "incidentes"

urlpatterns = [
    path("categorias/", CategoriaIncidenteListaView.as_view(), name="categorias"),
    path(
        "admin/categorias/", CategoriaAdministracionListaView.as_view(),
        name="categorias-admin",
    ),
    path(
        "admin/categorias/<int:id_categoria>/",
        CategoriaAdministracionDetalleView.as_view(), name="categoria-admin",
    ),
    path("incidentes/", IncidenteComunidadView.as_view(), name="comunidad"),
    path("incidentes/mios/", IncidentePropioListaView.as_view(), name="mios"),
    path(
        "incidentes/notificaciones/", IncidenteNotificacionesView.as_view(),
        name="notificaciones",
    ),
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
        "incidentes/<uuid:id_incidente>/validacion/",
        IncidenteModeracionView.as_view(),
        name="validacion",
    ),
    path(
        "incidentes/<uuid:id_incidente>/recepcion/",
        IncidenteRecepcionView.as_view(), name="recepcion",
    ),
    path(
        "incidentes/<uuid:id_incidente>/foto/",
        IncidenteFotoView.as_view(),
        name="foto",
    ),
]
