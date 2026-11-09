# syntax=docker/dockerfile:1

# La versión de Python debe ser la MISMA que usa el workflow (python-version)
ARG PYTHON_VERSION=3.13

# ---------- Etapa 1: compilar dependencias ----------
FROM python:${PYTHON_VERSION}-slim AS builder

ENV PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1

# Herramientas necesarias solo para compilar mysqlclient.
# Si usan PyMySQL (Python puro), esta línea se puede quitar.
RUN apt-get update && apt-get install -y --no-install-recommends \
        build-essential pkg-config default-libmysqlclient-dev \
    && rm -rf /var/lib/apt/lists/*

RUN python -m venv /opt/venv
ENV PATH="/opt/venv/bin:$PATH"

COPY requirements.txt .
RUN pip install -r requirements.txt

# ---------- Etapa 2: imagen final (más liviana) ----------
FROM python:${PYTHON_VERSION}-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PATH="/opt/venv/bin:$PATH"

# Librería de ejecución de MySQL (sin compiladores). Quitar si usan PyMySQL.
RUN apt-get update && apt-get install -y --no-install-recommends \
        libmariadb3 \
    && rm -rf /var/lib/apt/lists/*

# Usuario sin privilegios: el contenedor no corre como root
RUN useradd --create-home --uid 1000 appuser

WORKDIR /app
COPY --from=builder /opt/venv /opt/venv
COPY --chown=appuser:appuser . .

# Si usan archivos estáticos (admin de Django, DRF), descomenta:
# RUN python manage.py collectstatic --noinput

USER appuser
EXPOSE 8000

# CAMBIAR "nombre_proyecto" por la carpeta que contiene wsgi.py
# (gunicorn debe estar en requirements.txt)
CMD ["gunicorn", "nombre_proyecto.wsgi:application", "--bind", "0.0.0.0:8000", "--workers", "3"]