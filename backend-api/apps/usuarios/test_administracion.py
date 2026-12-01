from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from .authentication import emitir_sesion
from .models import Rol, Usuario


class UsuarioAdministracionTests(APITestCase):
    @classmethod
    def setUpTestData(cls):
        cls.admin = Usuario.objects.create_user(
            telefono="0990000001",
            nombre_completo="Administradora",
            codigo_comuna="prueba",
            rol=Rol.objects.get(nombre_rol=Rol.ADMINISTRADOR),
        )
        cls.ciudadano = Usuario.objects.create_user(
            telefono="0990000002",
            nombre_completo="Ciudadana",
            codigo_comuna="prueba",
        )

    def setUp(self):
        self.lista = reverse("usuarios_admin:lista")
        self.detalle = reverse("usuarios_admin:detalle", args=[self.ciudadano.pk])

    def autenticar(self, usuario):
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(usuario)}")

    def test_solo_administrador_puede_consultar_usuarios(self):
        self.assertEqual(
            self.client.get(self.lista).status_code, status.HTTP_401_UNAUTHORIZED
        )
        self.autenticar(self.ciudadano)
        self.assertEqual(
            self.client.get(self.lista).status_code, status.HTTP_403_FORBIDDEN
        )
        self.autenticar(self.admin)
        respuesta = self.client.get(self.lista)
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertEqual(respuesta.data["count"], 2)
        self.assertNotIn("codigo_comuna", respuesta.data["results"][0])
        self.assertNotIn("password", respuesta.data["results"][0])

    def test_asignacion_exige_password_y_revoca_sesion(self):
        token = emitir_sesion(self.ciudadano)
        self.autenticar(self.admin)
        datos = {"rol": Rol.COMITE}
        respuesta = self.client.patch(self.detalle, datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        datos["password"] = "Frase aislada para prueba 35!"
        respuesta = self.client.patch(self.detalle, datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertEqual(respuesta.data["rol"], Rol.COMITE)
        self.assertNotIn("password", respuesta.data)
        self.ciudadano.refresh_from_db()
        self.assertTrue(self.ciudadano.check_password(datos["password"]))
        self.assertFalse(self.ciudadano.is_staff)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")
        respuesta = self.client.get(reverse("usuarios:sesion"))
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)

    def test_reactivar_no_restaura_una_sesion_revocada(self):
        token = emitir_sesion(self.ciudadano)
        self.autenticar(self.admin)
        for activo in (False, True):
            respuesta = self.client.patch(
                self.detalle, {"activo": activo}, format="json"
            )
            self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")
        respuesta = self.client.get(reverse("usuarios:sesion"))
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)

    def test_administrador_no_puede_desactivarse(self):
        self.autenticar(self.admin)
        url = reverse("usuarios_admin:detalle", args=[self.admin.pk])
        respuesta = self.client.patch(url, {"activo": False}, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_403_FORBIDDEN)
