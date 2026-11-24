from rest_framework import generics, status
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.throttling import ScopedRateThrottle
from rest_framework.views import APIView

from .authentication import (
    SESION_DURACION_SEGUNDOS,
    AutenticacionSesion,
    emitir_sesion,
)
from .models import Usuario
from .serializers import (
    InicioSesionSerializer,
    UsuarioPerfilSerializer,
    UsuarioRegistroSerializer,
)


class UsuarioRegistroView(generics.CreateAPIView):
    queryset = Usuario.objects.all()
    serializer_class = UsuarioRegistroSerializer
    permission_classes = [AllowAny]
    authentication_classes = []


class InicioSesionView(APIView):
    permission_classes = [AllowAny]
    authentication_classes = []
    throttle_classes = [ScopedRateThrottle]
    throttle_scope = "inicio_sesion"

    def get_authenticate_header(self, request):
        return AutenticacionSesion().authenticate_header(request)

    def post(self, request):
        serializer = InicioSesionSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        return Response(
            {
                "token": emitir_sesion(serializer.validated_data["usuario"]),
                "expires_in": SESION_DURACION_SEGUNDOS,
            },
            headers={"Cache-Control": "no-store"},
        )


class SesionView(APIView):
    def get(self, request):
        return Response(status=status.HTTP_204_NO_CONTENT)


class UsuarioPerfilView(generics.RetrieveAPIView):
    serializer_class = UsuarioPerfilSerializer

    def get_object(self):
        return self.request.user

    def retrieve(self, request, *args, **kwargs):
        respuesta = super().retrieve(request, *args, **kwargs)
        respuesta["Cache-Control"] = "no-store"
        return respuesta
