from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from .models import Rol, Usuario


class UsuarioRegistroTests(APITestCase):

    @classmethod
    def setUpTestData(cls):
        cls.rol_ciudadano, _ = Rol.objects.get_or_create(
            nombre_rol=Rol.CIUDADANO
        )

        Rol.objects.get_or_create(
            nombre_rol=Rol.COMITE
        )

        Rol.objects.get_or_create(
            nombre_rol=Rol.ADMINISTRADOR
        )

    def setUp(self):
        self.url = reverse("usuarios:registro")

        self.datos_usuario = {
            "nombre_completo": "Maria Gonzalez",
            "telefono": "0991234567",
            "codigo_comuna": "CADEATE2026",
        }

    def test_registro_exitoso(self):
        response = self.client.post(
            self.url,
            self.datos_usuario,
            format="json",
        )

        self.assertEqual(
            response.status_code,
            status.HTTP_201_CREATED,
        )

        usuario = Usuario.objects.get(
            telefono=self.datos_usuario["telefono"]
        )

        self.assertEqual(
            usuario.nombre_completo,
            self.datos_usuario["nombre_completo"],
        )

        self.assertEqual(
            usuario.rol.nombre_rol,
            Rol.CIUDADANO,
        )

        self.assertFalse(
            usuario.has_usable_password()
        )

    def test_respuesta_no_expone_codigo_comuna(self):
        response = self.client.post(
            self.url,
            self.datos_usuario,
            format="json",
        )

        self.assertEqual(
            response.status_code,
            status.HTTP_201_CREATED,
        )

        self.assertNotIn(
            "codigo_comuna",
            response.data,
        )

        self.assertEqual(
            response.data["rol"],
            Rol.CIUDADANO,
        )

    def test_cliente_no_puede_asignarse_rol_administrador(self):
        datos = {
            **self.datos_usuario,
            "rol": Rol.ADMINISTRADOR,
        }

        response = self.client.post(
            self.url,
            datos,
            format="json",
        )

        self.assertEqual(
            response.status_code,
            status.HTTP_201_CREATED,
        )

        usuario = Usuario.objects.get(
            telefono=self.datos_usuario["telefono"]
        )

        self.assertEqual(
            usuario.rol.nombre_rol,
            Rol.CIUDADANO,
        )

    def test_nombre_completo_es_obligatorio(self):
        datos = {
            "telefono": "0991234567",
            "codigo_comuna": "CADEATE2026",
        }

        response = self.client.post(
            self.url,
            datos,
            format="json",
        )

        self.assertEqual(
            response.status_code,
            status.HTTP_400_BAD_REQUEST,
        )

        self.assertFalse(
            Usuario.objects.filter(
                telefono="0991234567"
            ).exists()
        )
