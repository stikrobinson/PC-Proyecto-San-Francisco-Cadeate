from django.conf import settings
from django.db import models


class CategoriaIncidente(models.Model):
    id_categoria = models.AutoField(primary_key=True)
    nombre = models.CharField(max_length=100, unique=True)
    descripcion = models.CharField(max_length=250, null=True, blank=True)

    class Meta:
        db_table = "categoria_incidente"
        ordering = ("nombre", "id_categoria")
        verbose_name = "categoría de incidente"
        verbose_name_plural = "categorías de incidentes"

    def __str__(self):
        return self.nombre


class Incidente(models.Model):
    id_incidente = models.UUIDField(primary_key=True, editable=False)
    creador = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.PROTECT,
        related_name="incidentes_creados",
        db_column="id_creador",
    )
    categoria = models.ForeignKey(
        CategoriaIncidente,
        on_delete=models.PROTECT,
        related_name="incidentes",
        db_column="id_categoria",
    )
    descripcion = models.TextField(null=True, blank=True)
    fecha_hora = models.DateTimeField(auto_now_add=True)

    class Meta:
        db_table = "incidente"
