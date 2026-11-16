from django.urls import path

from .views import UsuarioRegistroView

app_name = "usuarios"

urlpatterns = [
    path(
        "registro/",
        UsuarioRegistroView.as_view(),
        name="registro",
    ),
]
