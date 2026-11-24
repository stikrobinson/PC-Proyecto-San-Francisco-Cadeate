from rest_framework import generics
from rest_framework.parsers import JSONParser

from .models import CategoriaIncidente
from .serializers import CategoriaIncidenteSerializer, IncidenteCreacionSerializer


class CategoriaIncidenteListaView(generics.ListAPIView):
    queryset = CategoriaIncidente.objects.all()
    serializer_class = CategoriaIncidenteSerializer
    pagination_class = None


class IncidenteCreacionView(generics.CreateAPIView):
    serializer_class = IncidenteCreacionSerializer
    parser_classes = [JSONParser]

    def perform_create(self, serializer):
        serializer.save(creador=self.request.user)
