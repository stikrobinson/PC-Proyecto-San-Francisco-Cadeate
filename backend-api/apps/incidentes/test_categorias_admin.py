from uuid import uuid4

from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from apps.usuarios.authentication import emitir_sesion
from apps.usuarios.models import Rol, Usuario

from .models import CategoriaIncidente, Incidente


class CategoriaAdministracionTests(APITestCase):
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

    def autenticar(self, usuario):
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(usuario)}")

    def test_admin_gestiona_categoria_y_ciudadano_solo_ve_las_activas(self):
        lista = reverse("incidentes:categorias-admin")
        self.autenticar(self.ciudadano)
        datos = {"nombre": "Categoría experimental"}
        self.assertEqual(
            self.client.post(lista, datos, format="json").status_code,
            status.HTTP_403_FORBIDDEN,
        )
        self.autenticar(self.admin)
        creada = self.client.post(lista, datos, format="json")
        self.assertEqual(creada.status_code, status.HTTP_201_CREATED)
        pk = creada.data["id_categoria"]
        detalle = reverse("incidentes:categoria-admin", args=[pk])
        respuesta = self.client.patch(detalle, {"activa": False}, format="json")
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertFalse(respuesta.data["activa"])
        self.autenticar(self.ciudadano)
        catalogo = self.client.get(reverse("incidentes:categorias"))
        self.assertNotIn(pk, [categoria["id_categoria"] for categoria in catalogo.data])
        self.autenticar(self.admin)
        self.assertEqual(
            self.client.delete(detalle).status_code, status.HTTP_204_NO_CONTENT
        )

    def test_categoria_en_uso_se_conserva(self):
        categoria = CategoriaIncidente.objects.get(nombre="Inundación")
        Incidente.objects.create(
            id_incidente=uuid4(),
            categoria=categoria,
            creador=self.ciudadano,
        )
        self.autenticar(self.admin)
        detalle = reverse("incidentes:categoria-admin", args=[categoria.pk])
        self.assertEqual(
            self.client.delete(detalle).status_code, status.HTTP_409_CONFLICT
        )
        self.assertTrue(CategoriaIncidente.objects.filter(pk=categoria.pk).exists())
