from django.db import migrations

ROLES_INICIALES = [
    "Ciudadano",
    "Comité",
    "Administrador",
]


def crear_roles(apps, schema_editor):
    Rol = apps.get_model("usuarios", "Rol")

    database = schema_editor.connection.alias

    for nombre in ROLES_INICIALES:
        Rol.objects.using(database).get_or_create(
            nombre_rol=nombre
        )


class Migration(migrations.Migration):

    dependencies = [
        ("usuarios", "0001_initial"),
    ]

    operations = [
        migrations.RunPython(
            crear_roles,
            migrations.RunPython.noop,
        ),
    ]
