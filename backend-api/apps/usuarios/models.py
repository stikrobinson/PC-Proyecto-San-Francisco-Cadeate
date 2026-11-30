from django.contrib.auth.base_user import AbstractBaseUser, BaseUserManager
from django.contrib.auth.models import PermissionsMixin
from django.db import models


class Rol(models.Model):
    CIUDADANO = "Ciudadano"
    COMITE = "Comité"
    ADMINISTRADOR = "Administrador"

    id_rol = models.AutoField(
        primary_key=True,
        db_column="id_rol",
    )

    nombre_rol = models.CharField(
        max_length=50,
        unique=True,
    )

    class Meta:
        db_table = "rol"
        verbose_name = "rol"
        verbose_name_plural = "roles"

    def __str__(self):
        return self.nombre_rol


class UsuarioManager(BaseUserManager):
    use_in_migrations = True

    def create_user(
        self,
        telefono,
        nombre_completo,
        codigo_comuna,
        password=None,
        rol=None,
        **extra_fields,
    ):
        if not telefono:
            raise ValueError("El teléfono es obligatorio.")

        if not nombre_completo:
            raise ValueError("El nombre completo es obligatorio.")

        if not codigo_comuna:
            raise ValueError("El código de comuna es obligatorio.")

        if rol is None:
            rol = Rol.objects.get(
                nombre_rol=Rol.CIUDADANO
            )

        usuario = self.model(
            telefono=telefono,
            nombre_completo=nombre_completo,
            codigo_comuna=codigo_comuna,
            rol=rol,
            **extra_fields,
        )

        if password:
            usuario.set_password(password)
        else:
            usuario.set_unusable_password()

        usuario.save(using=self._db)

        return usuario

    def create_superuser(
        self,
        telefono,
        nombre_completo,
        codigo_comuna,
        password=None,
        **extra_fields,
    ):
        if not password:
            raise ValueError(
                "El administrador debe tener una contraseña."
            )

        extra_fields.setdefault("is_staff", True)
        extra_fields.setdefault("is_superuser", True)
        extra_fields.setdefault("is_active", True)

        if extra_fields.get("is_staff") is not True:
            raise ValueError("El administrador debe tener is_staff=True.")

        if extra_fields.get("is_superuser") is not True:
            raise ValueError(
                "El administrador debe tener is_superuser=True."
            )

        rol, _ = Rol.objects.get_or_create(
            nombre_rol=Rol.ADMINISTRADOR
        )

        return self.create_user(
            telefono=telefono,
            nombre_completo=nombre_completo,
            codigo_comuna=codigo_comuna,
            password=password,
            rol=rol,
            **extra_fields,
        )


class Usuario(AbstractBaseUser, PermissionsMixin):
    id_usuario = models.AutoField(
        primary_key=True,
        db_column="id_usuario",
    )

    nombre_completo = models.CharField(
        max_length=100,
    )

    telefono = models.CharField(
        max_length=15,
        unique=True,
    )

    codigo_comuna = models.CharField(
        max_length=20,
    )

    rol = models.ForeignKey(
        Rol,
        on_delete=models.PROTECT,
        related_name="usuarios",
        db_column="id_rol",
    )

    is_active = models.BooleanField(default=True)
    is_staff = models.BooleanField(default=False)
    version_sesion = models.PositiveIntegerField(default=0, editable=False)

    objects = UsuarioManager()

    USERNAME_FIELD = "telefono"

    REQUIRED_FIELDS = [
        "nombre_completo",
        "codigo_comuna",
    ]

    class Meta:
        db_table = "usuario"
        verbose_name = "usuario"
        verbose_name_plural = "usuarios"

    def __str__(self):
        return f"{self.nombre_completo} ({self.telefono})"
