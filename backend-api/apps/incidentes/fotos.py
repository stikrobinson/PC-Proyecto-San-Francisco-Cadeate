import warnings

from PIL import Image
from rest_framework import serializers

FORMATOS_FOTO = {"JPEG": "jpg", "PNG": "png"}
TAMANO_MAXIMO_FOTO = 5 * 1024 * 1024
PIXELES_MAXIMOS_FOTO = 24_000_000


def validar_foto(foto):
    if foto.size > TAMANO_MAXIMO_FOTO:
        raise serializers.ValidationError("La fotografía debe pesar como máximo 5 MiB.")

    formatos = tuple(FORMATOS_FOTO)
    try:
        with warnings.catch_warnings():
            warnings.simplefilter("error", Image.DecompressionBombWarning)
            with Image.open(foto, formats=formatos) as imagen:
                if imagen.width * imagen.height > PIXELES_MAXIMOS_FOTO:
                    raise serializers.ValidationError(
                        "La fotografía debe tener como máximo 24 megapíxeles."
                    )
                if getattr(imagen, "is_animated", False):
                    raise serializers.ValidationError(
                        "La fotografía debe ser estática."
                    )
                extension = FORMATOS_FOTO[imagen.format]
                imagen.verify()
            foto.seek(0)
            with Image.open(foto, formats=formatos) as imagen:
                imagen.load()
    except (
        OSError,
        SyntaxError,
        ValueError,
        Image.DecompressionBombError,
        Image.DecompressionBombWarning,
    ) as error:
        raise serializers.ValidationError(
            "Envía una fotografía JPEG o PNG válida."
        ) from error

    foto.seek(0)
    return foto, extension
