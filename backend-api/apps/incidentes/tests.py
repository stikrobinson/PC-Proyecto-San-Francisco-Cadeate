from uuid import uuid4

from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from apps.usuarios.authentication import emitir_sesion
from apps.usuarios.models import Rol, Usuario

from .models import CategoriaIncidente, Incidente


class CategoriaIncidenteListaTests(APITestCase):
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

    def test_lista_catalogo_para_todos_los_roles(self):
        categoria = CategoriaIncidente.objects.create(
            nombre="Caída de árbol",
            descripcion="Árbol caído en la vía.",
        )
        url = reverse("incidentes:categorias")
        for usuario in self.usuarios:
            with self.subTest(rol=usuario.rol.nombre_rol):
                respuesta = self.client.get(
                    url,
                    HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(usuario)}",
                )
                self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
                self.assertEqual(
                    [item["nombre"] for item in respuesta.data],
                    ["Caída de árbol", "Colapso de vía", "Deslizamiento", "Inundación"],
                )
                self.assertEqual(
                    respuesta.data[0],
                    {
                        "id_categoria": categoria.pk,
                        "nombre": categoria.nombre,
                        "descripcion": categoria.descripcion,
                    },
                )
                self.assertIsNone(respuesta.data[1]["descripcion"])

    def test_rechaza_acceso_sin_sesion(self):
        respuesta = self.client.get(reverse("incidentes:categorias"))
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)

    def test_no_permite_crear_categorias_en_el_listado(self):
        respuesta = self.client.post(
            reverse("incidentes:categorias"),
            {"nombre": "Nueva categoría"},
            format="json",
            HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(self.usuarios[2])}",
        )
        self.assertEqual(respuesta.status_code, status.HTTP_405_METHOD_NOT_ALLOWED)
        self.assertFalse(
            CategoriaIncidente.objects.filter(nombre="Nueva categoría").exists()
        )


class IncidenteCreacionTests(APITestCase):
    @classmethod
    def setUpTestData(cls):
        cls.creador = Usuario.objects.create_user(
            telefono="0991234567",
            nombre_completo="Persona reportante",
            codigo_comuna="COMUNA-PRUEBA",
        )
        cls.otro_usuario = Usuario.objects.create_user(
            telefono="0991234568",
            nombre_completo="Otra persona",
            codigo_comuna="COMUNA-PRUEBA",
        )
        cls.categoria = CategoriaIncidente.objects.get(nombre="Inundación")

    def setUp(self):
        self.url = reverse("incidentes:creacion")
        self.uuid = uuid4()
        self.datos = {
            "id_incidente": str(self.uuid),
            "id_categoria": self.categoria.pk,
        }
        self.client.credentials(
            HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(self.creador)}",
        )

    def test_crea_incidente_con_uuid_recibido_y_usuario_de_la_sesion(self):
        fecha_enviada = "2000-01-01T00:00:00Z"
        respuesta = self.client.post(
            self.url,
            {
                **self.datos,
                "descripcion": "La vía está inundada.",
                "id_creador": self.otro_usuario.pk,
                "fecha_hora": fecha_enviada,
            },
            format="json",
        )

        self.assertEqual(respuesta.status_code, status.HTTP_201_CREATED)
        incidente = Incidente.objects.get(pk=self.uuid)
        self.assertEqual(incidente.creador, self.creador)
        self.assertEqual(incidente.categoria, self.categoria)
        self.assertEqual(respuesta.data["id_incidente"], str(self.uuid))
        self.assertEqual(respuesta.data["id_categoria"], self.categoria.pk)
        self.assertEqual(respuesta.data["descripcion"], incidente.descripcion)
        self.assertNotEqual(respuesta.data["fecha_hora"], fecha_enviada)

    def test_rechaza_uuid_ausente_o_invalido(self):
        for datos in (
            {"id_categoria": self.categoria.pk},
            {**self.datos, "id_incidente": "uuid-invalido"},
        ):
            with self.subTest(datos=datos):
                respuesta = self.client.post(self.url, datos, format="json")
                self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
                self.assertIn("id_incidente", respuesta.data)
        self.assertFalse(Incidente.objects.exists())

    def test_rechaza_categoria_fuera_del_catalogo(self):
        datos = {**self.datos, "id_categoria": 2147483647}
        respuesta = self.client.post(self.url, datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("id_categoria", respuesta.data)
        self.assertFalse(Incidente.objects.exists())

    def test_uuid_en_uso_devuelve_conflicto_sin_modificar_el_original(self):
        creada = self.client.post(self.url, self.datos, format="json")
        self.assertEqual(creada.status_code, status.HTTP_201_CREATED)

        self.client.credentials(
            HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(self.otro_usuario)}",
        )
        repetida = self.client.post(
            self.url, {**self.datos, "descripcion": "Otro reporte."}, format="json"
        )

        self.assertEqual(repetida.status_code, status.HTTP_409_CONFLICT)
        self.assertEqual(set(repetida.data), {"detail"})
        self.assertEqual(Incidente.objects.count(), 1)
        incidente = Incidente.objects.get(pk=self.uuid)
        self.assertEqual(incidente.creador, self.creador)
        self.assertIsNone(incidente.descripcion)

    def test_rechaza_creacion_sin_sesion(self):
        self.client.credentials()
        respuesta = self.client.post(self.url, self.datos, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertFalse(Incidente.objects.exists())
