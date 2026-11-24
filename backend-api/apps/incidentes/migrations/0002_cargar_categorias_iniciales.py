from django.db import migrations

CATEGORIAS_INICIALES = ("Inundación", "Deslizamiento", "Colapso de vía")


def crear_categorias(apps, schema_editor):
    categoria = apps.get_model("incidentes", "CategoriaIncidente")
    categorias = categoria.objects.using(schema_editor.connection.alias)
    for nombre in CATEGORIAS_INICIALES:
        categorias.get_or_create(nombre=nombre)


class Migration(migrations.Migration):
    dependencies = [("incidentes", "0001_initial")]

    operations = [
        migrations.RunPython(crear_categorias, migrations.RunPython.noop),
    ]
