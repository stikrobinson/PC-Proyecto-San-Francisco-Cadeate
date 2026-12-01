from django.db import migrations, models


class Migration(migrations.Migration):
    dependencies = [("usuarios", "0002_cargar_roles_iniciales")]

    operations = [
        migrations.AddField(
            model_name="usuario",
            name="version_sesion",
            field=models.PositiveIntegerField(default=0, editable=False),
        ),
    ]
