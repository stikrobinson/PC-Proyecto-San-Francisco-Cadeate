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
