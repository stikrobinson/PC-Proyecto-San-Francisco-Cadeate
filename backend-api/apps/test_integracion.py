from io import BytesIO
from secrets import token_urlsafe
from tempfile import TemporaryDirectory
from uuid import uuid4

from django.core.cache import cache
from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import override_settings
from PIL import Image
from rest_framework.test import APIClient, APITestCase

from apps.usuarios.models import Rol, Usuario


@override_settings(CODIGO_COMUNA="comuna-integracion", INCIDENTE_NOTIFICACIONES=True)
class PlataformaIntegracionTests(APITestCase):
    def setUp(self):
        cache.clear()
        self.addCleanup(cache.clear)
        media = self.enterContext(TemporaryDirectory())
        self.enterContext(override_settings(MEDIA_ROOT=media))

    def registro(self, telefono, nombre):
        respuesta = APIClient().post(
            "/api/auth/registro/",
            {
                "nombre_completo": nombre,
                "telefono": telefono,
                "codigo_comuna": "comuna-integracion",
            },
            format="json",
        )
        self.assertEqual(respuesta.status_code, 201, respuesta.data)
        return respuesta.data["id_usuario"]

    def iniciar_sesion(self, telefono, password=None):
        cliente = APIClient()
        datos = {"telefono": telefono, "codigo_comuna": "comuna-integracion"}
        if password is not None:
            datos["password"] = password
        respuesta = cliente.post("/api/auth/login/", datos, format="json")
        self.assertEqual(respuesta.status_code, 200, respuesta.data)
        cliente.credentials(HTTP_AUTHORIZATION=f"Bearer {respuesta.data['token']}")
        return cliente

    def test_publicacion_y_ciclo_del_reporte_entre_los_tres_roles(self):
        clave_admin = token_urlsafe(24)
        Usuario.objects.create_superuser(
            telefono="0990000010",
            nombre_completo="Administradora de integración",
            codigo_comuna="comuna-integracion",
            password=clave_admin,
        )
        admin = self.iniciar_sesion("0990000010", clave_admin)
        self.registro("0990000011", "Reportante de integración")
        futuro_comite = self.registro("0990000012", "Integrante de Comité")
        self.registro("0990000013", "Vecina de integración")
        ciudadano = self.iniciar_sesion("0990000011")
        vecino = self.iniciar_sesion("0990000013")
        clave_comite = token_urlsafe(24)
        cambio = admin.patch(
            f"/api/usuarios/{futuro_comite}/",
            {
                "rol": Rol.COMITE,
                "password": clave_comite,
            },
            format="json",
        )
        self.assertEqual(cambio.status_code, 200, cambio.data)
        comite = self.iniciar_sesion("0990000012", clave_comite)
        self.assertEqual(comite.get("/api/auth/perfil/").data["rol"], Rol.COMITE)

        categoria = admin.post(
            "/api/admin/categorias/",
            {
                "nombre": "Vía afectada",
            },
            format="json",
        )
        self.assertEqual(categoria.status_code, 201, categoria.data)
        id_categoria = categoria.data["id_categoria"]
        catalogo = ciudadano.get("/api/categorias/").data
        self.assertIn(id_categoria, [entrada["id_categoria"] for entrada in catalogo])
        publicacion = admin.post(
            "/api/admin/contenido-preventivo/",
            {
                "titulo": "Vías seguras",
                "contenido": "Usa una vía alterna.",
            },
            format="json",
        )
        self.assertEqual(publicacion.status_code, 201, publicacion.data)
        self.assertEqual(
            vecino.get("/api/contenido-preventivo/").data[0]["titulo"], "Vías seguras"
        )

        uuid = str(uuid4())
        imagen = BytesIO()
        Image.new("RGB", (4, 4)).save(imagen, format="PNG")
        for codigo in (201, 200):
            respuesta = ciudadano.post(
                "/api/incidentes/",
                {
                    "id_incidente": uuid,
                    "id_categoria": id_categoria,
                    "latitud": "-1.9312",
                    "longitud": "-80.7458",
                    "foto": SimpleUploadedFile(
                        "prueba.png", imagen.getvalue(), "image/png"
                    ),
                },
            )
            self.assertEqual(respuesta.status_code, codigo, respuesta.data)

        recepcion = respuesta["Location"]
        detalle = f"/api/incidentes/{uuid}/"
        self.assertEqual(ciudadano.get(recepcion).data["estado"], "recibido")
        self.assertEqual(vecino.get(detalle).status_code, 404)
        self.assertEqual(comite.get("/api/incidentes/pendientes/").data["count"], 1)
        self.assertEqual(comite.get(f"{detalle}foto/").status_code, 200)
        moderado = comite.patch(
            f"{detalle}validacion/",
            {
                "estado": "validado",
                "gravedad": "Alto",
            },
            format="json",
        )
        self.assertEqual(moderado.status_code, 200, moderado.data)
        self.assertEqual(comite.get("/api/incidentes/pendientes/").data["count"], 0)
        self.assertEqual(ciudadano.get(recepcion).data["estado"], "validado")
        self.assertEqual(
            ciudadano.get("/api/incidentes/notificaciones/").data["count"], 1
        )
        comunitario = vecino.get(detalle).data
        self.assertEqual(comunitario["categoria_nombre"], "Vía afectada")
        self.assertNotIn("latitud", comunitario)
        self.assertNotIn("foto_url", comunitario)
        self.assertEqual(vecino.get(f"{detalle}foto/").status_code, 404)
