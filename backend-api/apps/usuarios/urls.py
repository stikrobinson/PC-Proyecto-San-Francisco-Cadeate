from django.urls import path

from .views import InicioSesionView, SesionView, UsuarioRegistroView

app_name = "usuarios"

urlpatterns = [
    path("login/", InicioSesionView.as_view(), name="login"),
    path("sesion/", SesionView.as_view(), name="sesion"),
    path(
        "registro/",
        UsuarioRegistroView.as_view(),
        name="registro",
    ),
]
