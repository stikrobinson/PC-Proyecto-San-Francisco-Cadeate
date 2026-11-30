from rest_framework import generics

from apps.usuarios.permissions import EsAdministrador

from .models import ContenidoPreventivo
from .serializers import ContenidoAdministracionSerializer, ContenidoConsultaSerializer


class ContenidoAdministracionListaView(generics.ListCreateAPIView):
    permission_classes = [EsAdministrador]
    serializer_class = ContenidoAdministracionSerializer
    queryset = ContenidoPreventivo.objects.all()


class ContenidoAdministracionDetalleView(generics.RetrieveUpdateDestroyAPIView):
    permission_classes = [EsAdministrador]
    serializer_class = ContenidoAdministracionSerializer
    queryset = ContenidoPreventivo.objects.all()
    lookup_field = "id_contenido"


class ContenidoListaView(generics.ListAPIView):
    serializer_class = ContenidoConsultaSerializer
    queryset = ContenidoPreventivo.objects.filter(activa=True)


class ContenidoDetalleView(generics.RetrieveAPIView):
    serializer_class = ContenidoConsultaSerializer
    queryset = ContenidoPreventivo.objects.filter(activa=True)
    lookup_field = "id_contenido"
