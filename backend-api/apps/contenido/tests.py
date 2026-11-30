from django.urls import reverse
from rest_framework import status
from rest_framework.test import APITestCase

from apps.usuarios.authentication import emitir_sesion
from apps.usuarios.models import Rol, Usuario


class ContenidoPreventivoTests(APITestCase):
    @classmethod
    def setUpTestData(cls):
        cls.usuarios = {
            rol: Usuario.objects.create_user(
                telefono=f"099000000{indice}",
                nombre_completo=f"Cuenta de prueba {rol}",
                codigo_comuna="prueba",
                rol=Rol.objects.get(nombre_rol=rol),
            )
            for indice, rol in enumerate((Rol.CIUDADANO, Rol.COMITE, Rol.ADMINISTRADOR))
        }

    def autenticar(self, rol):
        token = emitir_sesion(self.usuarios[rol])
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")

    def test_administrador_publica_y_controla_visibilidad_para_todos_los_roles(self):
        administracion = reverse("contenido:admin-lista")
        consulta = reverse("contenido:lista")
        datos = {"titulo": "Mochila de emergencia", "contenido": "Guarda agua potable."}

        self.assertEqual(
            self.client.get(consulta).status_code, status.HTTP_401_UNAUTHORIZED
        )
        for rol in (Rol.CIUDADANO, Rol.COMITE):
            self.autenticar(rol)
            respuesta = self.client.post(administracion, datos, format="json")
            self.assertEqual(respuesta.status_code, status.HTTP_403_FORBIDDEN)

        self.autenticar(Rol.ADMINISTRADOR)
        creada = self.client.post(administracion, datos, format="json")
        self.assertEqual(creada.status_code, status.HTTP_201_CREATED)
        pk = creada.data["id_contenido"]
        self.assertTrue(creada.data["fecha_publicacion"])
        for rol in self.usuarios:
            self.autenticar(rol)
            respuesta = self.client.get(consulta)
            self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
            self.assertEqual(respuesta.data[0]["id_contenido"], pk)

        self.autenticar(Rol.ADMINISTRADOR)
        admin_detalle = reverse("contenido:admin-detalle", args=[pk])
        detalle = reverse("contenido:detalle", args=[pk])
        cambio = self.client.patch(admin_detalle, {"activa": False}, format="json")
        self.assertEqual(cambio.status_code, status.HTTP_200_OK)
        self.assertEqual(
            self.client.get(detalle).status_code, status.HTTP_404_NOT_FOUND
        )
        self.assertEqual(self.client.get(consulta).data, [])
        self.assertEqual(
            self.client.delete(admin_detalle).status_code,
            status.HTTP_204_NO_CONTENT,
        )
