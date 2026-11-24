from django.urls import path

from .views import InicioSesionView, SesionView, UsuarioPerfilView, UsuarioRegistroView

app_name = "usuarios"

urlpatterns = [
    path("perfil/", UsuarioPerfilView.as_view(), name="perfil"),
    path("login/", InicioSesionView.as_view(), name="login"),
    path("sesion/", SesionView.as_view(), name="sesion"),
    path(
        "registro/",
        UsuarioRegistroView.as_view(),
        name="registro",
    ),
]
