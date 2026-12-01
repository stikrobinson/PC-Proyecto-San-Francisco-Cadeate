from io import BytesIO
from tempfile import TemporaryDirectory
from unittest.mock import patch
from uuid import uuid4

from django.core.files.base import ContentFile
from django.test import override_settings
from django.urls import reverse
from PIL import Image
from rest_framework import status
from rest_framework.test import APITestCase

from apps.usuarios.authentication import emitir_sesion
from apps.usuarios.models import Rol, Usuario

from .models import CategoriaIncidente, Incidente, IncidenteAuditoria


class ModeracionTests(APITestCase):
    @classmethod
    def setUpTestData(cls):
        cls.creador, cls.vecino, cls.comite, cls.admin = [
            Usuario.objects.create_user(
                telefono=f"099100200{indice}",
                nombre_completo=f"Persona {indice}",
                codigo_comuna="COMUNA-PRUEBA",
                rol=Rol.objects.get(nombre_rol=rol),
            )
            for indice, rol in enumerate(
                (Rol.CIUDADANO, Rol.CIUDADANO, Rol.COMITE, Rol.ADMINISTRADOR)
            )
        ]
        cls.categoria = CategoriaIncidente.objects.get(nombre="Inundación")
        cls.incidente = Incidente.objects.create(
            pk=uuid4(), creador=cls.creador, categoria=cls.categoria,
            descripcion="Detalle privado del incidente.",
        )
        cls.detalle = reverse("incidentes:detalle", args=[cls.incidente.pk])
        cls.validacion = reverse("incidentes:validacion", args=[cls.incidente.pk])

    def autenticar(self, usuario):
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {emitir_sesion(usuario)}")

    def test_notifica_solo_cambios_de_estado_del_creador_cuando_se_habilita(self):
        self.autenticar(self.comite)
        for cambio in ({"gravedad": "Alto"}, {"estado": "validado"}):
            respuesta = self.client.patch(self.validacion, cambio, format="json")
            self.assertEqual(respuesta.status_code, status.HTTP_200_OK)

        url = reverse("incidentes:notificaciones")
        self.autenticar(self.creador)
        with override_settings(INCIDENTE_NOTIFICACIONES=False):
            self.assertEqual(self.client.get(url).data["count"], 0)

        with override_settings(INCIDENTE_NOTIFICACIONES=True):
            eventos = self.client.get(url).data["results"]
            self.assertEqual(len(eventos), 1)
            self.assertEqual(eventos[0]["id_incidente"], str(self.incidente.pk))
            self.assertEqual(eventos[0]["estado_anterior"], "recibido")
            self.assertEqual(eventos[0]["estado_nuevo"], "validado")
            self.assertNotIn("actor", eventos[0])
            self.autenticar(self.vecino)
            self.assertEqual(self.client.get(url).data["count"], 0)

    def test_detalle_segun_estado_y_cuenta(self):
        self.assertEqual(self.client.get(self.detalle).status_code, 401)

        for usuario in (self.vecino, self.admin):
            with self.subTest(rol=usuario.rol.nombre_rol):
                self.autenticar(usuario)
                self.assertEqual(self.client.get(self.detalle).status_code, 404)

        for usuario in (self.creador, self.comite):
            with self.subTest(id_usuario=usuario.pk):
                self.autenticar(usuario)
                respuesta = self.client.get(self.detalle)
                self.assertEqual(respuesta.status_code, 200)
                self.assertEqual(
                    respuesta.data["descripcion"], self.incidente.descripcion
                )
                self.assertIsNone(respuesta.data["foto_url"])
                self.assertNotIn("id_creador", respuesta.data)

        Incidente.objects.filter(pk=self.incidente.pk).update(
            estado=Incidente.Estado.VALIDADO,
        )
        self.autenticar(self.vecino)
        respuesta = self.client.get(self.detalle)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.data["categoria_nombre"], self.categoria.nombre)
        campos_privados = {"id_creador", "latitud", "longitud", "descripcion"}
        campos_privados.add("foto_url")
        self.assertFalse(campos_privados & respuesta.data.keys())

    def test_foto_solo_para_creador_y_comite(self):
        media = self.enterContext(TemporaryDirectory())
        self.enterContext(override_settings(MEDIA_ROOT=media))
        foto = BytesIO()
        Image.new("RGB", (4, 4)).save(foto, format="PNG")
        self.incidente.foto_ruta.save("evidencia.png", ContentFile(foto.getvalue()))
        url = reverse("incidentes:foto", args=[self.incidente.pk])

        for usuario in (self.creador, self.comite):
            with self.subTest(id_usuario=usuario.pk):
                self.autenticar(usuario)
                self.assertEqual(self.client.get(self.detalle).data["foto_url"], url)
                respuesta = self.client.get(url)
                self.assertEqual(respuesta.status_code, status.HTTP_200_OK)
                self.assertEqual(respuesta["Content-Type"], "image/png")
                self.assertEqual(respuesta["Cache-Control"], "private, no-store")
                self.assertEqual(b"".join(respuesta.streaming_content), foto.getvalue())
                self.assertTrue(respuesta.closed)

        for usuario in (self.vecino, self.admin):
            with self.subTest(rol=usuario.rol.nombre_rol):
                self.autenticar(usuario)
                self.assertEqual(self.client.get(url).status_code, 404)

        self.autenticar(self.creador)
        self.incidente.foto_ruta.storage.delete(self.incidente.foto_ruta.name)
        self.assertEqual(self.client.get(url).status_code, 404)


    def test_pendientes_pagina_reportes_recibidos_solo_para_comite(self):
        url = reverse("incidentes:pendientes")
        Incidente.objects.create(
            pk=uuid4(), creador=self.creador, categoria=self.categoria,
            estado=Incidente.Estado.VALIDADO,
        )
        nuevo = Incidente.objects.create(
            pk=uuid4(), creador=self.vecino, categoria=self.categoria,
        )

        self.assertEqual(self.client.get(url).status_code, 401)
        for usuario in (self.creador, self.admin):
            with self.subTest(rol=usuario.rol.nombre_rol):
                self.autenticar(usuario)
                self.assertEqual(self.client.get(url).status_code, 403)

        self.autenticar(self.comite)
        pagina = self.client.get(url, {"page_size": 1}).data
        self.assertEqual(pagina["count"], 2)
        self.assertEqual(pagina["results"][0]["id_incidente"], str(nuevo.pk))
        self.assertIsNotNone(pagina["next"])
        segunda = self.client.get(url, {"page_size": 1, "page": 2}).data
        self.assertEqual(segunda["results"][0]["id_incidente"], str(self.incidente.pk))


    def moderar(self, **datos):
        return self.client.patch(self.validacion, datos, format="json")

    def test_solo_el_comite_puede_validar_o_rechazar(self):
        datos = {"estado": Incidente.Estado.VALIDADO}
        self.assertEqual(self.moderar(**datos).status_code, 401)
        for usuario in (self.creador, self.admin):
            with self.subTest(rol=usuario.rol.nombre_rol):
                self.autenticar(usuario)
                self.assertEqual(self.moderar(**datos).status_code, 403)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.estado, Incidente.Estado.RECIBIDO)

    def test_valida_un_incidente_recibido_y_bloquea_la_decision_opuesta(self):
        self.autenticar(self.comite)
        respuesta = self.moderar(estado=Incidente.Estado.VALIDADO)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.data["estado"], Incidente.Estado.VALIDADO)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.estado, Incidente.Estado.VALIDADO)
        respuesta = self.moderar(estado=Incidente.Estado.RECHAZADO)
        self.assertEqual(respuesta.status_code, 409)

    def test_rechaza_un_incidente_recibido(self):
        self.autenticar(self.comite)
        respuesta = self.moderar(estado=Incidente.Estado.RECHAZADO)
        self.assertEqual(respuesta.status_code, 200)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.estado, Incidente.Estado.RECHAZADO)
        respuesta = self.moderar(estado=Incidente.Estado.VALIDADO)
        self.assertEqual(respuesta.status_code, 409)


    def test_comite_ajusta_gravedad_y_pasa_de_validado_a_atendido(self):
        self.autenticar(self.comite)
        respuesta = self.moderar(gravedad=Incidente.Gravedad.MEDIO)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.data["estado"], Incidente.Estado.RECIBIDO)
        self.assertEqual(respuesta.data["gravedad"], Incidente.Gravedad.MEDIO)

        respuesta = self.moderar(estado=Incidente.Estado.ATENDIDO)
        self.assertEqual(respuesta.status_code, 409)

        respuesta = self.moderar(
            estado=Incidente.Estado.VALIDADO,
            gravedad=Incidente.Gravedad.ALTO,
        )
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.data["gravedad"], Incidente.Gravedad.ALTO)
        respuesta = self.moderar(estado=Incidente.Estado.ATENDIDO)
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta.data["estado"], Incidente.Estado.ATENDIDO)

        respuesta = self.moderar(gravedad=Incidente.Gravedad.BAJO)
        self.assertEqual(respuesta.status_code, 409)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.estado, Incidente.Estado.ATENDIDO)
        self.assertEqual(self.incidente.gravedad, Incidente.Gravedad.ALTO)

    def test_rechaza_gravedad_desconocida_y_solicitudes_sin_campos(self):
        self.autenticar(self.comite)
        self.assertEqual(self.moderar().status_code, 400)
        self.assertEqual(self.moderar(gravedad="Crítico").status_code, 400)


    def test_audita_cada_cambio_real_con_el_actor_de_la_sesion(self):
        otro_comite = Usuario.objects.create_user(
            telefono="0991002004",
            nombre_completo="Otra persona del Comité",
            codigo_comuna="COMUNA-PRUEBA",
            rol=self.comite.rol,
        )
        self.autenticar(self.comite)
        respuesta = self.moderar(
            estado=Incidente.Estado.VALIDADO,
            gravedad=Incidente.Gravedad.ALTO,
            id_validador=self.admin.pk,
        )
        self.assertEqual(respuesta.status_code, 200)
        self.assertNotIn("id_validador", respuesta.data)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.validador, self.comite)

        self.autenticar(otro_comite)
        respuesta = self.moderar(estado=Incidente.Estado.VALIDADO)
        self.assertEqual(respuesta.status_code, 200)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.validador, self.comite)
        respuesta = self.moderar(estado=Incidente.Estado.ATENDIDO)
        self.assertEqual(respuesta.status_code, 200)
        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.validador, otro_comite)

        historial = list(self.incidente.auditoria.all())
        self.assertEqual(len(historial), 2)
        self.assertEqual(
            (
                historial[0].actor_id,
                historial[0].estado_anterior,
                historial[0].estado_nuevo,
                historial[0].gravedad_anterior,
                historial[0].gravedad_nueva,
            ),
            (self.comite.pk, "recibido", "validado", "Bajo", "Alto"),
        )
        self.assertIsNotNone(historial[0].fecha_hora)
        self.assertEqual(
            (
                historial[1].actor_id,
                historial[1].estado_anterior,
                historial[1].estado_nuevo,
                historial[1].gravedad_anterior,
                historial[1].gravedad_nueva,
            ),
            (otro_comite.pk, "validado", "atendido", "Alto", "Alto"),
        )

    def test_error_de_auditoria_revierte_el_cambio_del_incidente(self):
        self.autenticar(self.comite)
        with (
            patch.object(
                IncidenteAuditoria.objects,
                "create",
                side_effect=RuntimeError("Fallo simulado de auditoría."),
            ),
            self.assertRaisesMessage(RuntimeError, "Fallo simulado"),
        ):
            self.moderar(
                estado=Incidente.Estado.VALIDADO,
                gravedad=Incidente.Gravedad.ALTO,
            )

        self.incidente.refresh_from_db()
        self.assertEqual(self.incidente.estado, Incidente.Estado.RECIBIDO)
        self.assertEqual(self.incidente.gravedad, Incidente.Gravedad.BAJO)
        self.assertIsNone(self.incidente.validador)
        self.assertFalse(self.incidente.auditoria.exists())
