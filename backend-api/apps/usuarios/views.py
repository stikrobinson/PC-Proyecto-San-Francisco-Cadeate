from rest_framework import generics
from rest_framework.permissions import AllowAny

from .models import Usuario
from .serializers import UsuarioRegistroSerializer


class UsuarioRegistroView(generics.CreateAPIView):
    queryset = Usuario.objects.all()
    serializer_class = UsuarioRegistroSerializer
    permission_classes = [AllowAny]
    authentication_classes = []
