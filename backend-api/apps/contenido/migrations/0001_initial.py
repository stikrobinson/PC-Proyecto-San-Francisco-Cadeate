from django.db import migrations, models


class Migration(migrations.Migration):
    initial = True
    dependencies = []

    operations = [
        migrations.CreateModel(
            name="ContenidoPreventivo",
            fields=[
                ("id_contenido", models.AutoField(primary_key=True, serialize=False)),
                ("titulo", models.CharField(max_length=150, unique=True)),
                ("contenido", models.TextField()),
                ("fecha_publicacion", models.DateTimeField(auto_now=True)),
                ("emoji", models.CharField(blank=True, max_length=16)),
                ("activa", models.BooleanField(default=True)),
            ],
            options={
                "db_table": "contenido_preventivo",
                "ordering": ("-fecha_publicacion", "-id_contenido"),
            },
        ),
    ]
