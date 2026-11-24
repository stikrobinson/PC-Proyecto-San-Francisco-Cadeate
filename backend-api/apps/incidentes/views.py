from rest_framework import generics

from .models import CategoriaIncidente
from .serializers import CategoriaIncidenteSerializer


class CategoriaIncidenteListaView(generics.ListAPIView):
    queryset = CategoriaIncidente.objects.all()
    serializer_class = CategoriaIncidenteSerializer
    pagination_class = None
