from django.db import models


class ContenidoPreventivo(models.Model):
    id_contenido = models.AutoField(primary_key=True)
    titulo = models.CharField(max_length=150, unique=True)
    contenido = models.TextField()
    fecha_publicacion = models.DateTimeField(auto_now=True)
    emoji = models.CharField(max_length=16, blank=True)
    activa = models.BooleanField(default=True)

    class Meta:
        db_table = "contenido_preventivo"
        ordering = ("-fecha_publicacion", "-id_contenido")
