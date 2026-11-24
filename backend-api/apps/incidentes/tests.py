from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from apps.usuarios.authentication import emitir_sesion
from apps.usuarios.models import Rol, Usuario

from .models import CategoriaIncidente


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
