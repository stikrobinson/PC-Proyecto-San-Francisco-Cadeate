from django.conf import settings
from django.db import models

from .fields import PuntoGPSField


class CategoriaIncidente(models.Model):
    id_categoria = models.AutoField(primary_key=True)
    nombre = models.CharField(max_length=100, unique=True)
    descripcion = models.CharField(max_length=250, null=True, blank=True)
    activa = models.BooleanField(default=True)

    class Meta:
        db_table = "categoria_incidente"
        ordering = ("nombre", "id_categoria")
        verbose_name = "categoría de incidente"
        verbose_name_plural = "categorías de incidentes"

    def __str__(self):
        return self.nombre


class Incidente(models.Model):
    class Gravedad(models.TextChoices):
        BAJO = "Bajo", "Bajo"
        MEDIO = "Medio", "Medio"
        ALTO = "Alto", "Alto"

    class Estado(models.TextChoices):
        RECIBIDO = "recibido", "Recibido"
        VALIDADO = "validado", "Validado"
        RECHAZADO = "rechazado", "Rechazado"
        ATENDIDO = "atendido", "Atendido"

    id_incidente = models.UUIDField(primary_key=True, editable=False)
    creador = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.PROTECT,
        related_name="incidentes_creados",
        db_column="id_creador",
    )
    validador = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.PROTECT,
        related_name="incidentes_moderados",
        db_column="id_validador",
        null=True,
        blank=True,
    )
    categoria = models.ForeignKey(
        CategoriaIncidente,
        on_delete=models.PROTECT,
        related_name="incidentes",
        db_column="id_categoria",
    )
    descripcion = models.TextField(null=True, blank=True)
    fecha_hora = models.DateTimeField(auto_now_add=True)
    gravedad = models.CharField(max_length=10, choices=Gravedad, default=Gravedad.BAJO)
    afecta_vulnerables = models.BooleanField(default=False)
    estado = models.CharField(max_length=10, choices=Estado, default=Estado.RECIBIDO)
    ubicacion = PuntoGPSField(srid=4326, null=True, blank=True, spatial_index=False)
    foto_ruta = models.FileField(upload_to="incidentes/", max_length=255, blank=True)

    class Meta:
        db_table = "incidente"
        ordering = ("-fecha_hora", "id_incidente")


class IncidenteAuditoria(models.Model):
    incidente = models.ForeignKey(
        Incidente,
        on_delete=models.CASCADE,
        related_name="auditoria",
    )
    actor = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.PROTECT,
        related_name="cambios_de_incidente",
    )
    fecha_hora = models.DateTimeField(auto_now_add=True)
    estado_anterior = models.CharField(max_length=10, choices=Incidente.Estado)
    estado_nuevo = models.CharField(max_length=10, choices=Incidente.Estado)
    gravedad_anterior = models.CharField(max_length=10, choices=Incidente.Gravedad)
    gravedad_nueva = models.CharField(max_length=10, choices=Incidente.Gravedad)

    class Meta:
        db_table = "incidente_auditoria"
        ordering = ("fecha_hora", "id")
