import logging
from uuid import uuid4

from django.contrib.gis.geos import Point
from django.db import IntegrityError, transaction
from django.shortcuts import get_object_or_404
from rest_framework import serializers, status
from rest_framework.exceptions import (
    APIException,
    AuthenticationFailed,
    PermissionDenied,
)

from apps.usuarios.models import Usuario

from .models import CategoriaIncidente, Incidente, IncidenteAuditoria
from .permissions import es_comite

logger = logging.getLogger(__name__)


class UUIDIncidenteEnUso(APIException):
    status_code = status.HTTP_409_CONFLICT
    default_detail = "Ya existe un incidente con ese UUID."
    default_code = "uuid_incidente_en_uso"


def registrar_incidente(
    *, id_incidente, creador, categoria, latitud, longitud, foto, **datos
):
    archivo, extension = foto
    foto_guardada = None
    try:
        with transaction.atomic():
            cuenta_activa = Usuario.objects.select_for_update().filter(
                pk=creador.pk, is_active=True
            )
            if not cuenta_activa.exists():
                raise AuthenticationFailed(
                    "La cuenta de la sesión ya no está disponible."
                )

            categoria_actual = CategoriaIncidente.objects.select_for_update().filter(
                pk=categoria.pk,
            ).first()
            if categoria_actual is None:
                raise serializers.ValidationError(
                    {"id_categoria": "La categoría ya no está disponible."},
                )

            # MySQL representa el antimeridiano en el intervalo (-180, 180].
            punto = Point(180.0 if longitud == -180 else longitud, latitud, srid=4326)
            incidente, creado = Incidente.objects.get_or_create(
                pk=id_incidente,
                defaults={
                    **datos,
                    "creador": creador,
                    "categoria": categoria,
                    "ubicacion": punto,
                },
            )
            if incidente.creador_id != creador.pk:
                raise UUIDIncidenteEnUso()

            if creado:
                if not categoria_actual.activa:
                    raise serializers.ValidationError(
                        {"id_categoria": "La categoría ya no está disponible."},
                    )
                foto_guardada = incidente.foto_ruta
                foto_guardada.save(f"{uuid4().hex}.{extension}", archivo, save=False)
                incidente.save(update_fields=["foto_ruta"])
                incidente.refresh_from_db(fields=["ubicacion"])

            return incidente, creado
    except Exception as error:
        if foto_guardada and foto_guardada.name:
            try:
                foto_guardada.delete(save=False)
            except OSError:
                logger.exception(
                    "No se pudo retirar la fotografía del reporte revertido."
                )
        if isinstance(error, IntegrityError) and not CategoriaIncidente.objects.filter(
            pk=categoria.pk
        ).exists():
            raise serializers.ValidationError(
                {"id_categoria": "La categoría ya no está disponible."}
            ) from error
        raise


class TransicionIncidenteNoPermitida(APIException):
    status_code = status.HTTP_409_CONFLICT
    default_detail = "El incidente no admite esa transición de estado."
    default_code = "transicion_incidente_no_permitida"


TRANSICIONES_INCIDENTE = {
    Incidente.Estado.RECIBIDO: (Incidente.Estado.VALIDADO, Incidente.Estado.RECHAZADO),
    Incidente.Estado.VALIDADO: (Incidente.Estado.ATENDIDO,),
}


@transaction.atomic
def moderar_incidente(*, id_incidente, actor, estado=None, gravedad=None):
    cuenta_habilitada = Usuario.objects.select_for_update().filter(
        pk=actor.pk, rol_id=actor.rol_id, is_active=True,
    )
    if not es_comite(actor) or not cuenta_habilitada.exists():
        raise PermissionDenied("Esta operación requiere el rol Comité.")

    incidente = get_object_or_404(
        Incidente.objects.select_for_update(), pk=id_incidente,
    )
    cambios = {
        campo: valor
        for campo, valor in (("estado", estado), ("gravedad", gravedad))
        if valor is not None and valor != getattr(incidente, campo)
    }
    if not cambios:
        return incidente

    estados_permitidos = TRANSICIONES_INCIDENTE.get(incidente.estado, ())
    if "estado" in cambios and estado not in estados_permitidos:
        raise TransicionIncidenteNoPermitida()
    if "gravedad" in cambios and not estados_permitidos:
        raise TransicionIncidenteNoPermitida(
            "La gravedad solo se puede ajustar en reportes recibidos o validados."
        )

    estado_anterior = incidente.estado
    gravedad_anterior = incidente.gravedad
    for campo, valor in cambios.items():
        setattr(incidente, campo, valor)
    incidente.validador = actor
    incidente.save(update_fields=[*cambios, "validador"])
    IncidenteAuditoria.objects.create(
        incidente=incidente,
        actor=actor,
        estado_anterior=estado_anterior,
        estado_nuevo=incidente.estado,
        gravedad_anterior=gravedad_anterior,
        gravedad_nueva=incidente.gravedad,
    )
    return incidente
