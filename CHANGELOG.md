# Changelog

Todos los cambios relevantes de la Plataforma Cadeate se documentan en este archivo.

El formato se basa en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

<!--
GUÍA PARA ACTUALIZAR ESTE ARCHIVO

- Añade las entradas bajo "[Sin publicar]" cuando se fusiona un PR a `main`.
- Empieza cada entrada con el componente afectado en negrita: **mobile**, **backend**, **docs** o **repo**.
- Cuando sea posible, referencia el requerimiento, regla o caso de uso (RF-04, RN-22, CU-02) y el PR o issue (#12).
- Equivalencia entre tipos de Conventional Commits y secciones:
    feat              -> Añadido
    refactor, perf    -> Cambiado
    fix               -> Corregido
    (eliminaciones)   -> Eliminado
    (funciones que se retiran próximamente) -> Obsoleto
    (cambios de seguridad) -> Seguridad
  Los commits `docs`, `style`, `test`, `build`, `ci` y `chore` normalmente no se listan,
  salvo que afecten a quien usa o desarrolla el proyecto.
- Los cambios que rompen compatibilidad (`!` o BREAKING CHANGE) se destacan con "**BREAKING:**".
-->

## [Sin publicar]

### Añadido

- **mobile:** publicación del AAB como artefacto y asset de un GitHub Release tras pasar las verificaciones en `main`, con una etiqueta automática por ejecución.
- **mobile:** inicia sesión y conecta las pantallas administrativas con la API. Los reportes con fotografía y GPS se sincronizan por UUID con WorkManager, y el Comité puede revisar sus pendientes (RF-01 a RF-05, RF-07 y CU-03).
- **backend:** documentación del contrato REST y prueba integrada de los tres roles (05-027).
- **backend:** bandeja opcional de cambios de estado de reportes propios (05-026, RN-28).
- **backend:** confirmación de recepción y consulta privada del estado por UUID (05-025, RN-29).
- **backend:** consulta autenticada de las publicaciones preventivas activas para todos los roles (05-024, RF-07 y RN-24).
- **backend:** gestión administrativa de publicaciones preventivas, con opción de ocultarlas (05-023, CU-04 y RN-23 a RN-25).
- **backend:** gestión administrativa de categorías con altas, edición, activación y eliminación de categorías sin incidentes (05-022, RN-09).
- **backend:** consulta administrativa de usuarios, asignación de roles y control de acceso de cuentas (05-021, RN-05 y RN-06).
- **backend:** último validador e historial de cambios de estado y gravedad registrados en la misma transacción (05-020, CU-03).
- **backend:** ajuste de gravedad y transición a atendido desde la API del Comité (05-019, RF-08, RN-15 y RN-16).
- **backend:** validación y rechazo de incidentes recibidos por el Comité (05-018, CU-03, RN-15).
- **backend:** cola paginada de incidentes recibidos para el Comité (05-017, CU-03).
- **backend:** detalle de incidentes según visibilidad y acceso privado a la evidencia (05-016, RF-05).
- **backend:** validación del creador, categoría, prioridad, ubicación y foto de incidentes, almacenamiento privado y reintentos por UUID. Listados paginados de reportes propios y comunitarios (05-008 a 05-015, RF-05, RF-08, RN-08 a RN-13 y RN-22).
- **backend:** creación autenticada de incidentes con el UUID de la app y fecha del servidor mediante `POST /api/incidentes/` (05-007, RN-07, RN-08, RN-11, RN-22).
- **backend:** catálogo inicial y listado autenticado de categorías de incidentes con `GET /api/categorias/` (05-006, RN-09).
- **backend:** consulta del perfil y rol propios con `GET /api/auth/perfil/` (05-005).
- **backend:** inicio de sesión con teléfono y código de comuna, emisión de token Bearer y verificación de sesión (05-004).
- **docs:** Ficha Técnica del Sistema, versión 0.1, como documento de referencia del proyecto (alcance, requerimientos, casos de uso, reglas de negocio, arquitectura, tecnologías y modelo de seguridad).
- **repo:** estructura de monorepo con `mobile-android/` (frontend) y `backend-api/` (backend).
- **docs:** `README.md` raíz con la descripción del proyecto, arquitectura, convención de commits (Conventional Commits) y flujo de trabajo con GitHub Flow y Pull Requests.
- **docs:** `mobile-android/README.md` con decisiones de diseño, prerrequisitos y guía de entorno local de la app Android.
- **docs:** `backend-api/README.md` con decisiones de diseño, borrador de endpoints, prerrequisitos y guía de entorno local de la API.
- **repo:** `CHANGELOG.md` para el historial de cambios del proyecto.
- **backend:** endpoint `POST /api/auth/registro/` — registro de usuario con nombre, teléfono y código de comuna; rol `Ciudadano` asignado por defecto; `codigo_comuna` de solo escritura (RN-01, RN-03, RF-01 — actividad 05-001).
- **backend:** modelos `Rol` y `Usuario` personalizados (`AUTH_USER_MODEL`) con `telefono` como identificador único y FK a `Rol`; migraciones `0001_initial` y `0002_cargar_roles_iniciales` con los tres roles del sistema (RN-04, RN-05).
- **backend:** `ruff.toml` con configuración de linter para el proyecto Django (ignora `RUF012` — falso positivo en clases del framework).

### Cambiado

- **backend:** la imagen Docker se publica en GHCR al pasar el CI en `main`, con etiquetas `latest` y `sha-<corto>`.
- **docs:** los README de los módulos describen su estructura actual y el comportamiento vigente del CI.
- **mobile:** el stack de la app cambia de Java, MVC y SQLite a **Kotlin, arquitectura por capas (presentación, dominio, datos) y Room**. Los métodos de dominio del diagrama de clases pasan a casos de uso.
- **backend:** el stack de la API cambia de Spring Boot a **Django (con Django REST Framework) y MySQL**. Los cambios de esquema se gestionan con migraciones de Django.
- **docs:** los README raíz, `mobile-android` y `backend-api` reflejan las nuevas tecnologías. Quedan pendientes de actualizar las secciones 5.2 a 5.4, el diagrama de clases y el diccionario de datos de la Ficha Técnica (por ejemplo, el UUID de `CHAR(36)` a `CHAR(32)` en Django).

### Corregido

- **backend:** el registro valida el código de comuna y evita duplicados entre formatos locales e internacionales del mismo teléfono (05-002 y 05-003).

### Eliminado

- **repo:** flujos de GitHub Release independientes activados por tags de versión; Android ahora crea su Release después de validar el CI y el backend publica su imagen en GHCR.
- **backend:** scaffold Django duplicado en `backend-api/backend_api/`; el proyecto activo usa `config/`.

### Seguridad
