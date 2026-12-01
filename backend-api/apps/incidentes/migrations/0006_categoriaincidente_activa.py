from django.db import migrations, models


class Migration(migrations.Migration):
    dependencies = [("incidentes", "0005_validador_y_auditoria")]

    operations = [
        migrations.AddField(
            model_name="categoriaincidente",
            name="activa",
            field=models.BooleanField(default=True),
        ),
    ]
