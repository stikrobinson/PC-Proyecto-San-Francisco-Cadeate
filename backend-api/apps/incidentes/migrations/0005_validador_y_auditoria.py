from django.conf import settings
from django.db import migrations, models


class Migration(migrations.Migration):
    dependencies = [
        ("incidentes", "0004_datos_y_estado_incidente"),
        migrations.swappable_dependency(settings.AUTH_USER_MODEL),
    ]

    operations = [
        migrations.AddField(
            model_name="incidente",
            name="validador",
            field=models.ForeignKey(
                blank=True,
                db_column="id_validador",
                null=True,
                on_delete=models.PROTECT,
                related_name="incidentes_moderados",
                to=settings.AUTH_USER_MODEL,
            ),
        ),
        migrations.CreateModel(
            name="IncidenteAuditoria",
            fields=[
                (
                    "id",
                    models.AutoField(
                        auto_created=True,
                        primary_key=True,
                        serialize=False,
                        verbose_name="ID",
                    ),
                ),
                ("fecha_hora", models.DateTimeField(auto_now_add=True)),
                (
                    "estado_anterior",
                    models.CharField(
                        choices=[
                            ("recibido", "Recibido"),
                            ("validado", "Validado"),
                            ("rechazado", "Rechazado"),
                            ("atendido", "Atendido"),
                        ],
                        max_length=10,
                    ),
                ),
                (
                    "estado_nuevo",
                    models.CharField(
                        choices=[
                            ("recibido", "Recibido"),
                            ("validado", "Validado"),
                            ("rechazado", "Rechazado"),
                            ("atendido", "Atendido"),
                        ],
                        max_length=10,
                    ),
                ),
                (
                    "gravedad_anterior",
                    models.CharField(
                        choices=[("Bajo", "Bajo"), ("Medio", "Medio"), ("Alto", "Alto")],
                        max_length=10,
                    ),
                ),
                (
                    "gravedad_nueva",
                    models.CharField(
                        choices=[("Bajo", "Bajo"), ("Medio", "Medio"), ("Alto", "Alto")],
                        max_length=10,
                    ),
                ),
                (
                    "actor",
                    models.ForeignKey(
                        on_delete=models.PROTECT,
                        related_name="cambios_de_incidente",
                        to=settings.AUTH_USER_MODEL,
                    ),
                ),
                (
                    "incidente",
                    models.ForeignKey(
                        on_delete=models.CASCADE,
                        related_name="auditoria",
                        to="incidentes.incidente",
                    ),
                ),
            ],
            options={
                "db_table": "incidente_auditoria",
                "ordering": ("fecha_hora", "id"),
            },
        ),
    ]
