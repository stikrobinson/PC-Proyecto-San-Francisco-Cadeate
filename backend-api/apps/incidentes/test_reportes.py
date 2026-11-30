from io import BytesIO
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
from uuid import uuid4

from django.core.files.uploadedfile import SimpleUploadedFile
from django.db import connection
from django.test import override_settings
from django.urls import reverse
from PIL import Image
from rest_framework import status
from rest_framework.test import APITestCase

from apps.usuarios.authentication import emitir_sesion
from apps.usuarios.models import Usuario

from .fotos import TAMANO_MAXIMO_FOTO
from .models import CategoriaIncidente, Incidente


class ReportesTests(APITestCase):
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
        media = self.enterContext(TemporaryDirectory())
        self.enterContext(override_settings(MEDIA_ROOT=media))
        self.media = Path(media)
        self.url = reverse("incidentes:comunidad")
        self.uuid = uuid4()
        self.datos = {
            "id_incidente": str(self.uuid),
            "id_categoria": self.categoria.pk,
            "latitud": "-1.792",
            "longitud": "-80.755",
        }
        self.autenticar(self.creador)

    def autenticar(self, usuario):
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(usuario)}")

    def crear_reporte(self, **datos):
        imagen = BytesIO()
        Image.new("RGB", (4, 4)).save(imagen, format="PNG")
        foto = SimpleUploadedFile(
            "../../nombre-original.jpg", imagen.getvalue(), content_type="image/jpeg"
        )
        return self.client.post(self.url, {"foto": foto, **self.datos, **datos})

    def archivos(self):
        return [ruta for ruta in self.media.rglob("*") if ruta.is_file()]

    def test_crea_incidente_y_persiste_foto_y_point_en_el_orden_correcto(self):
        respuesta = self.crear_reporte(
            id_creador=self.otro_usuario.pk,
            fecha_hora="2000-01-01T00:00:00Z",
            gravedad=Incidente.Gravedad.ALTO,
            afecta_vulnerables="true",
            estado=Incidente.Estado.VALIDADO,
            descripcion="La vía está inundada.",
        )
        self.assertEqual(respuesta.status_code, status.HTTP_201_CREATED, respuesta.data)
        incidente = Incidente.objects.get(pk=self.uuid)
        self.assertEqual(incidente.creador, self.creador)
        self.assertEqual(incidente.categoria, self.categoria)
        self.assertGreater(incidente.fecha_hora.year, 2000)
        self.assertEqual(incidente.estado, Incidente.Estado.RECIBIDO)
        self.assertEqual(incidente.gravedad, Incidente.Gravedad.ALTO)
        self.assertTrue(incidente.afecta_vulnerables)
        self.assertAlmostEqual(incidente.ubicacion.x, -80.755)
        self.assertAlmostEqual(incidente.ubicacion.y, -1.792)
        with connection.cursor() as cursor:
            cursor.execute(
                "SELECT ST_SRID(ubicacion), ST_Longitude(ubicacion),"
                " ST_Latitude(ubicacion) FROM incidente WHERE id_incidente = %s",
                [self.uuid.hex],
            )
            srid, longitud, latitud = cursor.fetchone()
        self.assertEqual(srid, 4326)
        self.assertAlmostEqual(longitud, -80.755)
        self.assertAlmostEqual(latitud, -1.792)
        self.assertRegex(incidente.foto_ruta.name, r"^incidentes/[a-f0-9]{32}\.png$")
        self.assertEqual(self.archivos(), [self.media / incidente.foto_ruta.name])
        self.assertEqual(respuesta.data["id_incidente"], str(self.uuid))
        self.assertTrue(respuesta.data["tiene_foto"])
        self.assertNotIn("foto_ruta", respuesta.data)

    def test_confirmacion_reutiliza_fecha_y_expone_estado_solo_al_dueno(self):
        creada = self.crear_reporte()
        repetida = self.crear_reporte()
        self.assertEqual(creada.status_code, status.HTTP_201_CREATED)
        self.assertEqual(repetida.status_code, status.HTTP_200_OK)
        ruta = creada["Location"]
        self.assertEqual(ruta, repetida["Location"])
        Incidente.objects.filter(pk=self.uuid).update(estado=Incidente.Estado.VALIDADO)
        respuesta = self.client.get(ruta)
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertEqual(respuesta.data, {
            "id_incidente": str(self.uuid),
            "fecha_hora": creada.data["fecha_hora"],
            "estado": Incidente.Estado.VALIDADO,
        })
        self.autenticar(self.otro_usuario)
        self.assertEqual(self.client.get(ruta).status_code, status.HTTP_404_NOT_FOUND)

    def test_categoria_inactiva_rechaza_envios_nuevos_y_permite_reintento(self):
        self.assertEqual(self.crear_reporte().status_code, status.HTTP_201_CREATED)
        self.categoria.activa = False
        self.categoria.save(update_fields=["activa"])
        self.assertEqual(self.crear_reporte().status_code, status.HTTP_200_OK)
        respuesta = self.crear_reporte(id_incidente=str(uuid4()))
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertIn("id_categoria", respuesta.data)
        self.assertEqual(Incidente.objects.count(), 1)
        self.assertEqual(len(self.archivos()), 1)

    def test_rechaza_datos_invalidos_antes_de_guardar(self):
        campos = (
            ("id_incidente", "uuid-invalido"),
            ("id_categoria", 2_147_483_647),
            ("gravedad", "Urgente"),
            ("afecta_vulnerables", "quizás"),
            ("latitud", "91"),
            ("latitud", "nan"),
            ("longitud", "-181"),
            ("longitud", "inf"),
            ("foto", SimpleUploadedFile("falsa.png", b"no es imagen")),
            (
                "foto",
                SimpleUploadedFile("grande.jpg", b"x" * (TAMANO_MAXIMO_FOTO + 1)),
            ),
        )
        for nombre, valor in campos:
            with self.subTest(campo=nombre):
                respuesta = self.crear_reporte(**{nombre: valor})
                self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
                self.assertIn(nombre, respuesta.data)
        self.assertFalse(Incidente.objects.exists())
        self.assertEqual(self.archivos(), [])

    def test_requiere_uuid_coordenadas_y_foto_para_un_reporte_nuevo(self):
        del self.datos["id_incidente"], self.datos["latitud"]
        respuesta = self.client.post(self.url, self.datos)
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.assertEqual(set(respuesta.data), {"id_incidente", "latitud", "foto"})

    def test_rechaza_sesion_ausente_o_de_cuenta_desactivada(self):
        Usuario.objects.filter(pk=self.creador.pk).update(is_active=False)
        self.assertEqual(self.crear_reporte().status_code, status.HTTP_401_UNAUTHORIZED)
        self.client.credentials()
        self.assertEqual(self.crear_reporte().status_code, status.HTTP_401_UNAUTHORIZED)
        self.assertFalse(Incidente.objects.exists())

    def test_reintento_propio_devuelve_original_y_otro_usuario_recibe_conflicto(self):
        creada = self.crear_reporte(descripcion="Reporte original.")
        self.assertEqual(creada.status_code, status.HTTP_201_CREATED, creada.data)
        foto_original = self.archivos()
        repetida = self.crear_reporte(descripcion="Texto modificado.")
        self.assertEqual(repetida.status_code, status.HTTP_200_OK)
        self.assertEqual(repetida.data, creada.data)

        self.autenticar(self.otro_usuario)
        conflicto = self.crear_reporte()
        self.assertEqual(conflicto.status_code, status.HTTP_409_CONFLICT)
        self.assertEqual(set(conflicto.data), {"detail"})
        self.assertEqual(Incidente.objects.count(), 1)
        self.assertEqual(self.archivos(), foto_original)

    def test_error_de_base_de_datos_revierte_incidente_y_retira_foto(self):
        guardar = Incidente.save

        def fallar_al_asociar_foto(incidente, *args, **kwargs):
            if kwargs.get("update_fields") == ["foto_ruta"]:
                raise RuntimeError("Error simulado al guardar la referencia.")
            return guardar(incidente, *args, **kwargs)

        with (
            patch.object(Incidente, "save", fallar_al_asociar_foto),
            self.assertRaisesMessage(RuntimeError, "Error simulado"),
        ):
            self.crear_reporte()

        self.assertFalse(Incidente.objects.exists())
        self.assertEqual(self.archivos(), [])

    def registrar_en_db(self, **campos):
        return Incidente.objects.create(
            id_incidente=uuid4(),
            **{"creador": self.creador, "categoria": self.categoria, **campos},
        )

    def test_listado_propio_pagina_y_preserva_registros_anteriores(self):
        primero = self.registrar_en_db(descripcion="Reporte anterior.")
        segundo = self.registrar_en_db(estado=Incidente.Estado.RECHAZADO)
        self.registrar_en_db(creador=self.otro_usuario)
        url = reverse("incidentes:mios")

        pagina1 = self.client.get(url, {"page_size": 1}).data
        pagina2 = self.client.get(url, {"page_size": 1, "page": 2}).data
        self.assertEqual(pagina1["count"], 2)
        self.assertEqual(pagina1["results"][0]["id_incidente"], str(segundo.pk))
        reporte_anterior = pagina2["results"][0]
        self.assertEqual(reporte_anterior["id_incidente"], str(primero.pk))
        self.assertIsNone(reporte_anterior["latitud"])
        self.assertIsNone(reporte_anterior["longitud"])
        self.assertFalse(reporte_anterior["tiene_foto"])

    def test_listado_comunitario_aplica_visibilidad_filtros_y_privacidad(self):
        visible = self.registrar_en_db(
            estado=Incidente.Estado.VALIDADO,
            gravedad=Incidente.Gravedad.ALTO,
            descripcion="Texto privado.",
            foto_ruta="incidentes/foto-privada.png",
        )
        self.registrar_en_db(estado=Incidente.Estado.ATENDIDO)
        self.registrar_en_db(estado=Incidente.Estado.RECHAZADO)
        self.registrar_en_db()
        self.autenticar(self.otro_usuario)

        self.assertEqual(self.client.get(self.url).data["count"], 2)
        respuesta = self.client.get(
            self.url,
            {
                "id_categoria": self.categoria.pk,
                "estado": "validado",
                "gravedad": "Alto",
            },
        )
        self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
        self.assertEqual(respuesta.data["count"], 1)
        reporte = respuesta.data["results"][0]
        self.assertEqual(reporte["id_incidente"], str(visible.pk))
        self.assertEqual(reporte["categoria_nombre"], self.categoria.nombre)
        self.assertEqual(
            set(reporte),
            {
                "id_incidente", "id_categoria", "fecha_hora", "gravedad",
                "afecta_vulnerables", "estado", "categoria_nombre",
            },
        )
        recibidos = self.client.get(self.url, {"estado": "recibido"})
        self.assertEqual(recibidos.data["count"], 0)
        respuesta = self.client.get(self.url, {"estado": "no-existe"})
        self.assertEqual(respuesta.status_code, status.HTTP_400_BAD_REQUEST)
        self.client.credentials()
        sin_sesion = self.client.get(self.url)
        self.assertEqual(sin_sesion.status_code, status.HTTP_401_UNAUTHORIZED)
