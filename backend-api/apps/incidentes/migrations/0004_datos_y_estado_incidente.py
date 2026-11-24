from django.db import migrations, models

from apps.incidentes.fields import PuntoGPSField


class Migration(migrations.Migration):
    dependencies = [("incidentes", "0003_incidente")]

    operations = [
        migrations.AddField(
            model_name="incidente",
            name="gravedad",
            field=models.CharField(
                choices=[("Bajo", "Bajo"), ("Medio", "Medio"), ("Alto", "Alto")],
                default="Bajo",
                max_length=10,
            ),
        ),
        migrations.AddField(
            model_name="incidente",
            name="afecta_vulnerables",
            field=models.BooleanField(default=False),
        ),
        migrations.AddField(
            model_name="incidente",
            name="estado",
            field=models.CharField(
                choices=[
                    ("recibido", "Recibido"),
                    ("validado", "Validado"),
                    ("rechazado", "Rechazado"),
                    ("atendido", "Atendido"),
                ],
                default="recibido",
                max_length=10,
            ),
        ),
        migrations.AddField(
            model_name="incidente",
            name="ubicacion",
            field=PuntoGPSField(blank=True, null=True, spatial_index=False, srid=4326),
        ),
        migrations.AddField(
            model_name="incidente",
            name="foto_ruta",
            field=models.FileField(blank=True, max_length=255, upload_to="incidentes/"),
        ),
        migrations.AlterModelOptions(
            name="incidente",
            options={"ordering": ("-fecha_hora", "id_incidente")},
        ),
    ]
