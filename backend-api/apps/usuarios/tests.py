from unittest.mock import patch

from django.core.cache import cache
from django.test import override_settings
from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from .authentication import emitir_sesion
from .models import Rol, Usuario


@override_settings(CODIGO_COMUNA="CADEATE2026")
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

    def test_rechaza_telefono_invalido(self):
        datos = {**self.datos_usuario, "telefono": "12345"}
        respuesta = self.client.post(self.url, datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("telefono", respuesta.data)

    def test_dos_formatos_del_mismo_numero_no_crean_dos_cuentas(self):
        datos = {**self.datos_usuario, "telefono": "+593991234567"}
        respuesta = self.client.post(self.url, datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_201_CREATED)
        self.assertEqual(respuesta.data["telefono"], "0991234567")
        respuesta = self.client.post(self.url, self.datos_usuario, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)

    def test_rechaza_codigo_de_comuna_incorrecto(self):
        datos = {**self.datos_usuario, "codigo_comuna": "incorrecto"}
        respuesta = self.client.post(self.url, datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("codigo_comuna", respuesta.data)
        self.assertFalse(Usuario.objects.exists())

    @override_settings(CODIGO_COMUNA="")
    def test_no_registra_si_no_hay_codigo_configurado(self):
        respuesta = self.client.post(self.url, self.datos_usuario, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("codigo_comuna", respuesta.data)


@override_settings(CODIGO_COMUNA="COMUNA-PRUEBA")
class SesionTests(APITestCase):
    @classmethod
    def setUpTestData(cls):
        cls.usuario = Usuario.objects.create_user(
            telefono="0991234567",
            nombre_completo="María González",
            codigo_comuna="COMUNA-PRUEBA",
        )

    def setUp(self):
        cache.clear()
        self.addCleanup(cache.clear)
        self.login = reverse("usuarios:login")
        self.sesion = reverse("usuarios:sesion")
        self.datos = {
            "telefono": self.usuario.telefono,
            "codigo_comuna": "COMUNA-PRUEBA",
        }

    def iniciar_sesion(self, **datos):
        return self.client.post(self.login, {**self.datos, **datos}, format="json")

    def autenticar(self):
        respuesta = self.iniciar_sesion()
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertEqual(respuesta["Cache-Control"], "no-store")
        self.assertEqual(respuesta.data["expires_in"], 2592000)
        self.assertEqual(set(respuesta.data), {"token", "expires_in"})
        token = respuesta.data["token"]
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")
        return token

    def test_emite_y_valida_la_sesion(self):
        self.autenticar()
        self.assertEqual(
            self.client.get(self.sesion).status_code, status.HTTP_204_NO_CONTENT,
        )

    def test_rechaza_sesion_ausente_y_token_alterado(self):
        self.assertEqual(
            self.client.get(self.sesion).status_code, status.HTTP_401_UNAUTHORIZED,
        )
        token = self.autenticar()
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {token}alterado")
        self.assertEqual(
            self.client.get(self.sesion).status_code, status.HTTP_401_UNAUTHORIZED,
        )

    def test_rechaza_sesion_expirada(self):
        self.autenticar()
        with patch("apps.usuarios.authentication.SESION_DURACION_SEGUNDOS", -1):
            respuesta = self.client.get(self.sesion)
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)

    def test_rechaza_codigo_incorrecto_y_telefono_desconocido(self):
        for datos in ({"codigo_comuna": "INCORRECTO"}, {"telefono": "0990000000"}):
            with self.subTest(datos=datos):
                respuesta = self.iniciar_sesion(**datos)
                self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)
                self.assertEqual(
                    respuesta.data["detail"], "Las credenciales son inválidas.",
                )

    @override_settings(CODIGO_COMUNA="")
    def test_rechaza_login_sin_codigo_configurado(self):
        self.assertEqual(
            self.iniciar_sesion().status_code, status.HTTP_401_UNAUTHORIZED,
        )

    def test_rechaza_acceso_de_usuario_desactivado(self):
        self.autenticar()
        Usuario.objects.filter(pk=self.usuario.pk).update(is_active=False)
        self.assertEqual(
            self.client.get(self.sesion).status_code, status.HTTP_401_UNAUTHORIZED,
        )
        self.assertEqual(
            self.iniciar_sesion().status_code, status.HTTP_401_UNAUTHORIZED,
        )

    def test_cambio_de_rol_invalida_sesion_y_exige_contrasena_personal(self):
        self.autenticar()
        self.usuario.rol = Rol.objects.get(nombre_rol=Rol.COMITE)
        self.usuario.set_password("clave-personal-de-prueba")
        self.usuario.save()
        self.assertEqual(
            self.client.get(self.sesion).status_code, status.HTTP_401_UNAUTHORIZED,
        )
        self.assertEqual(
            self.iniciar_sesion().status_code, status.HTTP_401_UNAUTHORIZED,
        )
        respuesta = self.iniciar_sesion(password="clave-personal-de-prueba")
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)

    def test_limita_intentos_de_login(self):
        for _ in range(10):
            respuesta = self.iniciar_sesion(codigo_comuna="INCORRECTO")
            self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertEqual(
            self.iniciar_sesion().status_code, status.HTTP_429_TOO_MANY_REQUESTS,
        )


class UsuarioPerfilTests(APITestCase):
    @classmethod
    def setUpTestData(cls):
        cls.usuarios = [
            Usuario.objects.create_user(
                telefono=f"099123456{indice}",
                nombre_completo=f"Usuario {rol}",
                codigo_comuna="COMUNA-PRUEBA",
                rol=Rol.objects.get(nombre_rol=rol),
            )
            for indice, rol in enumerate((Rol.CIUDADANO, Rol.COMITE, Rol.ADMINISTRADOR))
        ]

    def test_devuelve_solo_el_perfil_propio_para_cada_rol(self):
        url = reverse("usuarios:perfil")
        for usuario in self.usuarios:
            with self.subTest(rol=usuario.rol.nombre_rol):
                otro_usuario = next(u for u in self.usuarios if u != usuario)
                respuesta = self.client.get(
                    url,
                    {"id_usuario": otro_usuario.pk},
                    HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(usuario)}",
                )
                self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
                self.assertEqual(respuesta["Cache-Control"], "no-store")
                self.assertEqual(
                    respuesta.data,
                    {
                        "id_usuario": usuario.pk,
                        "nombre_completo": usuario.nombre_completo,
                        "telefono": usuario.telefono,
                        "rol": usuario.rol.nombre_rol,
                    },
                )

    def test_rechaza_acceso_sin_sesion(self):
        respuesta = self.client.get(reverse("usuarios:perfil"))
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)
