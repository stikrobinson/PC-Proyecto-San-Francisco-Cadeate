# backend-api

API REST de la Plataforma Cadeate, construida con **Django** (con Django REST Framework) y **MySQL**. Es la única vía de acceso a la base de datos central: aplica las reglas de negocio, valida los datos y controla los permisos por rol.


## Contenido

1. [Alcance de este componente](#1-alcance-de-este-componente)
2. [Decisiones de diseño](#2-decisiones-de-diseño)
3. [Estructura del módulo](#3-estructura-del-módulo)
4. [Prerrequisitos](#4-prerrequisitos)
5. [Guía paso a paso del entorno local](#5-guía-paso-a-paso-del-entorno-local)
6. [Variables de entorno](#6-variables-de-entorno)
7. [Pruebas](#7-pruebas)
8. [Integración continua, Docker y publicación](#8-integración-continua-docker-y-publicación)

---

## 1. Alcance de este componente

| Responsabilidad | Referencia |
|-----------------|------------|
| Registro e identificación de usuarios (teléfono + código de comuna) | RN-01 a RN-04 |
| Control de acceso por rol (Ciudadano, Comité, Administrador) | RN-05, RN-06 |
| Recepción y consulta de incidentes, con sincronización idempotente | CU-02, RN-22 |
| Validación y priorización de incidentes por el Comité | CU-03, RN-15, RN-16 |
| Gestión de contenido preventivo por el Administrador | CU-04, RN-23 a RN-25 |
| Gestión de categorías de incidentes | RN-09 |
| Almacenamiento de fotografías y persistencia en MySQL | 5.6.7, 5.6.9 |

---

## 2. Decisiones de diseño

### 2.1 Capas

```text
App móvil → HTTPS → API REST (vistas/serializers) → Servicios (reglas de negocio) → Modelos/ORM → MySQL
```

- **Vistas y serializers (DRF):** reciben la petición, validan el formato, delegan y responden. Sin reglas de negocio.
- **Servicios (`services.py` de cada app):** aplican las reglas de negocio (RN) y las transiciones de estado.
- **Modelos (ORM de Django):** único punto de acceso a MySQL.

La app **nunca** accede directamente a la base de datos (5.6.5, 5.6.9).

### 2.2 El servidor no confía en el cliente

Todo dato recibido se valida antes de procesarse o guardarse (5.6.5). En Django esto se apoya en los *serializers* de DRF y en los validadores de los modelos:

- formato del teléfono y longitud del nombre;
- existencia y validez del código de comuna;
- existencia de la categoría;
- gravedad dentro de `Bajo`, `Medio`, `Alto`;
- formato válido del UUID;
- longitud máxima de descripciones;
- coordenadas dentro de rangos válidos;
- formato y tamaño permitidos de las fotos;
- existencia de los usuarios e incidentes involucrados.

El ORM de Django parametriza las consultas, por lo que los datos del usuario no se interpretan como instrucciones SQL. **No se arman consultas con concatenación de texto**; si alguna vez hace falta SQL crudo, se usan parámetros.

### 2.3 Usuarios, identificación y roles

- Se define un **modelo de usuario personalizado** (`AUTH_USER_MODEL`) desde la primera migración, con `telefono` como identificador único y `rol` como clave foránea. Cambiarlo después de migrar es muy costoso, por eso se decide al inicio.
- El acceso es por **teléfono + código de comuna**, sin contraseña personal. El **código de comuna no es una contraseña**: solo valida pertenencia a la comunidad (5.6.1).
- Cada usuario tiene **un único rol** (RN-05).
- La **sesión persistente** usa un token Bearer firmado con vigencia de 30 días.

### 2.4 Autorización por rol en el backend

La interfaz móvil oculta funciones según el rol, pero **la verificación real ocurre aquí** (5.6.2), con clases de permiso de DRF (por ejemplo `EsComite`, `EsAdministrador`). Ejemplo: una petición para validar un incidente hecha por un usuario sin rol Comité se rechaza.

| Operación | Rol permitido |
|-----------|---------------|
| Registrar incidente, ver reportes accesibles, consultar contenido preventivo | Ciudadano, Comité, Administrador |
| Validar, rechazar, priorizar y cambiar el estado de incidentes | **Comité** (RN-15) |
| Crear, modificar o eliminar contenido preventivo | **Administrador** (RN-23) |
| Gestionar usuarios y categorías | **Administrador** |

Detalle importante: en la validación, el `id_validador` se toma **del usuario autenticado** (`request.user`), no de lo que envíe el cliente.

### 2.5 Sincronización idempotente (CU-02, RN-22)

El UUID generado en la app es la clave primaria. La primera solicitud válida
devuelve `201`. Un reintento válido con el mismo UUID y creador devuelve `200`
con el reporte original y la app puede marcarlo como sincronizado. Un UUID
asociado a otra cuenta devuelve `409` sin revelar el reporte.

La clave primaria garantiza un solo registro por UUID. El alta y la asociación
de la referencia de la foto comparten una transacción. Un reintento nunca
reemplaza los datos ni vuelve a guardar la foto.

Hay que distinguir dos casos (5.6.11):

| Caso | Tratamiento |
|------|-------------|
| **Duplicado técnico:** el mismo reporte reenviado por fallas de conexión | Se evita automáticamente por UUID. |
| **Reportes ciudadanos del mismo evento:** distintas personas reportan lo mismo | Pueden coexistir; los gestiona el Comité (RN-14). |

### 2.6 Modelo de datos y MySQL

Tablas: `rol`, `usuario`, `categoria_incidente`, `incidente`, `contenido_preventivo` (diccionario de datos, 4.3), definidas como **modelos de Django** y creadas con **migraciones**.

- **UUID:** `incidente.id_incidente` es un `UUIDField` como clave primaria y **sin autogeneración en el servidor**: lo asigna la app. Con MySQL, Django lo guarda como `CHAR(32)` (sin guiones), no `CHAR(36)` como indica el diccionario de datos. Es equivalente, y la API sigue enviando y recibiendo el formato con guiones. Ver [pendientes](#8-pendientes-de-definir).
- **Ubicación**. GeoDjango guarda un `POINT` con SRID 4326. El backend usa el orden (longitud, latitud) al intercambiar el punto con MySQL. Los reportes anteriores a esta migración pueden tener ubicación nula y no tener una foto registrada. Los reportes nuevos requieren ambos datos.
- Los valores permitidos de gravedad se restringen con `choices` y validación del serializer.
- Las relaciones y restricciones del modelo (claves foráneas, `unique`, `null`) preservan la consistencia (5.6.9).
- Todos los cambios de esquema se hacen **solo con migraciones** versionadas en el repositorio. No se modifica la base manualmente.

### 2.7 Fotografías

- `foto_ruta` guarda una referencia relativa. El archivo vive en `MEDIA_ROOT`, bajo un nombre generado por el servidor.
- La API acepta JPEG y PNG estáticos de hasta 5 MiB y 24 megapíxeles. Comprueba el contenido antes de guardar el archivo.
- El cliente envía la foto en `multipart/form-data` por HTTPS en producción.
- Mantén `MEDIA_ROOT` como almacenamiento privado. Las respuestas del API indican si hay foto mediante `tiene_foto`.

### 2.8 Privacidad en las respuestas

Cuando otros usuarios consultan incidentes (RF-05), los serializers de lectura **no incluyen datos personales del reportante** si no son necesarios para gestionar el evento (5.6.12).

### 2.9 Manejo de errores

- Un manejador de excepciones de DRF centraliza las respuestas y devuelve un mensaje comprensible con un código de error estable.
- **Nunca** se devuelven al cliente consultas SQL, direcciones internas, nombres de clases, trazas ni credenciales (5.6.13). El detalle técnico va solo a los logs del servidor.
- En producción `DEBUG` debe estar en `False`: con `DEBUG=True` Django muestra páginas con información interna.

### 2.10 Comunicación segura y configuración

- En producción la API se publica **solo por HTTPS** (5.6.4), con el TLS terminado en el servidor web o proxy y la redirección a HTTPS activa en Django.
- Las credenciales de base de datos, la `SECRET_KEY` y las claves externas **no están en el código ni en el repositorio** (5.6.10). Se leen desde **variables de entorno**. El repositorio solo incluye `.env.example` con valores ficticios.
- `ALLOWED_HOSTS` se configura por entorno.

### 2.11 Endpoints implementados

Las rutas terminan en `/`, convención por defecto de DRF.

| Estado | Método | Ruta | Descripción | Acceso |
|--------|--------|------|-------------|--------|
| ✅ Implementado | `POST` | `/api/auth/registro/` | Registro con nombre, teléfono y código de comuna. | Público |
| ✅ Implementado | `POST` | `/api/auth/login/` | Identificación y emisión de token de sesión. | Público |
| ✅ Implementado | `GET` | `/api/auth/sesion/` | Confirma la validez de la sesión sin devolver datos personales. | Autenticado |
| ✅ Implementado | `GET` | `/api/auth/perfil/` | Perfil y rol del usuario autenticado. | Autenticado |
| ✅ Implementado | `GET` | `/api/categorias/` | Lista de categorías de incidente. | Autenticado |
| ✅ Implementado | `POST` | `/api/incidentes/` | Recibe un reporte con el UUID de la app, GPS y fotografía. | Autenticado |
| ✅ Implementado | `GET` | `/api/incidentes/` | Lista comunitaria de incidentes validados y atendidos. | Autenticado |
| ✅ Implementado | `GET` | `/api/incidentes/mios/` | Lista paginada de reportes propios en cualquier estado. | Autenticado |
| ✅ Implementado | `GET` | `/api/incidentes/pendientes/` | Cola paginada de incidentes recibidos. | Comité |
| ✅ Implementado | `GET` | `/api/incidentes/{uuid}/` | Detalle según la cuenta y el estado del incidente. | Autenticado |
| ✅ Implementado | `GET` | `/api/incidentes/{uuid}/foto/` | Fotografía privada del incidente. | Creador o Comité |
| ✅ Implementado | `PATCH` | `/api/incidentes/{uuid}/validacion/` | Valida, rechaza, ajusta la gravedad o marca como atendido. | Comité |
| ✅ Implementado | `GET` | `/api/incidentes/{uuid}/recepcion/` | Confirmación y estado actual del reporte. | Creador |
| ✅ Implementado | `GET` | `/api/incidentes/notificaciones/` | Historial de cambios de estado con notificaciones habilitadas. | Creador |
| ✅ Implementado | `GET` | `/api/usuarios/` | Lista paginada de cuentas. | Administrador |
| ✅ Implementado | `GET` / `PATCH` | `/api/usuarios/{id}/` | Consulta, activación, desactivación y asignación de roles. | Administrador |
| ✅ Implementado | `GET` / `POST` | `/api/admin/categorias/` | Lista completa y creación de categorías. | Administrador |
| ✅ Implementado | `GET` / `PUT` / `PATCH` / `DELETE` | `/api/admin/categorias/{id}/` | Consulta, actualización y eliminación de una categoría. | Administrador |
| ✅ Implementado | `GET` | `/api/contenido-preventivo/` y `/api/contenido-preventivo/{id}/` | Consulta de publicaciones activas. | Autenticado |
| ✅ Implementado | `GET` / `POST` | `/api/admin/contenido-preventivo/` | Lista completa y publicación. | Administrador |
| ✅ Implementado | `GET` / `PUT` / `PATCH` / `DELETE` | `/api/admin/contenido-preventivo/{id}/` | Consulta, actualización y eliminación de una publicación. | Administrador |

#### `POST /api/auth/registro/`

Registra un nuevo usuario con rol **Ciudadano** por defecto. No requiere autenticación.

**Request** — `Content-Type: application/json`

```json
{
  "nombre_completo": "Maria Gonzalez",
  "telefono": "0991234567",
  "codigo_comuna": "CADEATE2026"
}
```

| Campo | Tipo | Obligatorio | Notas |
|-------|------|-------------|-------|
| `nombre_completo` | string | ✅ | Máximo 100 caracteres. |
| `telefono` | string | ✅ | Teléfono ecuatoriano fijo o móvil, con `0` inicial o `+593`. Se almacena con `0` inicial y debe ser único (RN-01, RN-02). |
| `codigo_comuna` | string | ✅ | Valida pertenencia a la comunidad (RN-03). No se devuelve en la respuesta. |

**Respuesta exitosa** — `201 Created`

```json
{
  "id_usuario": 1,
  "nombre_completo": "Maria Gonzalez",
  "telefono": "0991234567",
  "rol": "Ciudadano"
}
```

> El campo `codigo_comuna` es de **solo escritura**: se acepta en el request pero nunca se devuelve en la respuesta.
> El campo `rol` es de **solo lectura**: el cliente no puede asignarlo. Todo usuario nuevo recibe el rol `Ciudadano`.

**Errores**

| Código | Situación | Cuerpo de ejemplo |
|--------|-----------|-------------------|
| `400 Bad Request` | Campo obligatorio, teléfono inválido o duplicado, o código de comuna incorrecto. | `{"codigo_comuna": ["El código de comuna no es válido."]}` |

---

### Sesión de la API (05-004)

Envía `telefono` y `codigo_comuna` como JSON a `POST /api/auth/login/`.
Las cuentas de Comité y Administrador requieren además `password`. La
contraseña personal debe estar configurada en la cuenta antes del primer acceso
con permisos elevados.

El login devuelve `200` con `token` y `expires_in` (segundos). Usa
`Authorization: Bearer <token>` en las llamadas autenticadas por HTTPS.
`GET /api/auth/sesion/` devuelve `204` si el token es válido. Un token
expirado, un cambio de contraseña o rol, o una cuenta desactivada requieren
autenticarse de nuevo con una cuenta habilitada.

Las solicitudes incompletas devuelven `400` y las credenciales o sesiones
inválidas devuelven `401`. El login limita solicitudes por IP a 10 por minuto
por proceso con la caché local predeterminada y devuelve `429` al exceder el límite.

### Consulta del perfil (05-005)

Envía `Authorization: Bearer <token>` a `GET /api/auth/perfil/`. Con una sesión
válida devuelve `200` con el perfil de la cuenta autenticada. El campo `rol`
contiene `Ciudadano`, `Comité` o `Administrador`.

```json
{
  "id_usuario": 1,
  "nombre_completo": "María González",
  "telefono": "0991234567",
  "rol": "Ciudadano"
}
```

Una sesión ausente o inválida devuelve `401`.

### Catálogo de categorías (05-006)

`GET /api/categorias/` acepta sesiones de Ciudadano, Comité y Administrador.
Envía `Authorization: Bearer <token>`. La API devuelve `200` con un arreglo
de categorías activas ordenado por nombre. Cada elemento incluye `id_categoria`, `nombre` y
`descripcion`, que puede ser `null`. Una sesión ausente o inválida devuelve `401`.

### Envío y consulta de incidentes (05-007 a 05-015)

Envía la sesión Bearer y un formulario `multipart/form-data` a
`POST /api/incidentes/`. Usa un UUID generado por la app y un identificador
de `GET /api/categorias/`.

| Campo | Requisito |
|-------|-----------|
| `id_incidente` | UUID del reporte. |
| `id_categoria` | Identificador de una categoría activa para reportes nuevos. |
| `latitud`, `longitud` | Valores decimales finitos entre −90 y 90 y entre −180 y 180, respectivamente. MySQL representa −180 como 180. |
| `foto` | Archivo JPEG o PNG estático de hasta 5 MiB y 24 megapíxeles. |
| `gravedad` | `Bajo`, `Medio` o `Alto`. Por defecto `Bajo`. |
| `afecta_vulnerables` | Booleano. Por defecto `false`. |
| `descripcion` | Texto opcional. |

```bash
curl -X POST "$API_URL/api/incidentes/" \
  -H "Authorization: Bearer $TOKEN" \
  -F "id_incidente=5eb7b8df-ab17-4eaf-bf89-b3cc0406bda2" \
  -F "id_categoria=$ID_CATEGORIA" \
  -F "latitud=-1.792" -F "longitud=-80.755" \
  -F "gravedad=Medio" -F "afecta_vulnerables=false" \
  -F "foto=@foto.jpg"
```

El backend toma el creador de la sesión, registra `fecha_hora` y asigna el
estado `recibido`. La respuesta usa `201` al guardar y `200` al confirmar un
reintento del mismo creador. Datos inválidos devuelven `400`, una sesión
inválida devuelve `401`, el UUID de otra cuenta devuelve `409` y un tipo de
solicitud distinto de multipart devuelve `415`.

`GET /api/incidentes/mios/` devuelve todos los estados del usuario autenticado,
incluidos su descripción, coordenadas y `tiene_foto`. `GET /api/incidentes/`
muestra a los tres roles el resumen de reportes `validado` y `atendido`. Este
resumen contiene UUID, categoría, fecha, gravedad, afectación a vulnerables y
estado. Las consultas comunitarias admiten filtros por `id_categoria`,
`estado` y `gravedad`.

Ambos listados devuelven `count`, `next`, `previous` y `results`, del más
reciente al más antiguo. Usa `page` y `page_size`. El tamaño predeterminado
es 20 y el máximo es 100.

### Detalle y evidencia de incidentes (05-016)

El creador y el Comité pueden consultar el detalle en cualquier estado. Reciben
la descripción, las coordenadas y `foto_url` si hay evidencia. Los demás
usuarios autenticados pueden consultar el detalle de incidentes validados o
atendidos y reciben el resumen con el nombre de la categoría. Las respuestas
omiten identidad y contacto del reportante.

Envía el mismo token Bearer a `foto_url` para obtener el JPEG o PNG. El acceso a
la foto se comprueba en cada solicitud. Un incidente fuera de la visibilidad de
la cuenta, o una fotografía que ya no está disponible, devuelve `404`.

### Incidentes pendientes del Comité (05-017)

`GET /api/incidentes/pendientes/` lista únicamente reportes en estado
`recibido`, del más reciente al más antiguo. Usa la misma paginación que los
demás listados. Cada entrada incluye el UUID para consultar el detalle
y la evidencia.

### Moderación del Comité (05-018 a 05-020)

Envía un `PATCH` con JSON a `/api/incidentes/{uuid}/validacion/` y un token del
Comité. Incluye `estado`, `gravedad` o ambos. Por ejemplo,
`{"estado":"validado","gravedad":"Alto"}`.

| Estado actual | Transiciones permitidas | Ajuste de gravedad |
|--------------|--------------------------|--------------------|
| `recibido` | `validado` o `rechazado` | Sí |
| `validado` | `atendido` | Sí |
| `rechazado` | Estado final | No |
| `atendido` | Estado final | No |

La gravedad admite `Bajo`, `Medio` y `Alto`. La API devuelve `200` con el
detalle actualizado o con el estado actual si el cambio solicitado ya está
aplicado. Una transición no permitida devuelve `409`. Un cuerpo sin campos
de moderación o con un valor fuera de las opciones devuelve `400`.

Cada cambio efectivo guarda el último validador en el incidente y agrega
una entrada de auditoría con la cuenta del Comité, fecha y valores anteriores
y nuevos de estado y gravedad. El cambio y el historial se guardan juntos.
Las respuestas de la API omiten la identidad del validador y los reintentos
sin cambios no agregan otra entrada.

### Administración de usuarios y categorías (05-021 y 05-022)

`GET /api/usuarios/` devuelve `count`, `next`, `previous` y `results`. Cada resultado incluye `id_usuario`, `nombre_completo`, `telefono`, `rol` y `activo`. Cambia el rol o el acceso con `PATCH /api/usuarios/{id}/`. Al asignar el rol Comité o Administrador, envía `password` con la contraseña personal de la cuenta. La respuesta omite las credenciales. Los cambios de rol o acceso invalidan las sesiones ya emitidas. La cuenta que hace la solicitud y las cuentas de Django Admin se administran fuera de este endpoint.

```json
{
  "activo": false
}
```

Para crear una categoría usa `POST /api/admin/categorias/` con `{"nombre":"Vía bloqueada","descripcion":"Obstrucciones de acceso"}`. Actualiza sus campos o envía `{"activa":false}` mediante `PATCH /api/admin/categorias/{id}/`. Un `DELETE` exitoso devuelve `204`. Si tiene incidentes asociados, devuelve `409` con `{"detail":"Esta categoría tiene incidentes asociados. Puedes desactivarla."}`. La desactivación conserva el historial y permite repetir un envío que el servidor ya recibió.

### Contenido preventivo (05-023 y 05-024)

`POST /api/admin/contenido-preventivo/` admite `titulo`, `contenido` y, opcionalmente, `emoji` y `activa`. El contenido puede ser texto educativo o una URL. El servidor añade `id_contenido` y actualiza `fecha_publicacion` al guardar. El catálogo autenticado devuelve las publicaciones activas y su detalle. El listado administrativo incluye las publicaciones ocultas.

```json
{
  "titulo": "Mochila de emergencia",
  "contenido": "Incluye agua, una linterna y un botiquín.",
  "emoji": "🎒",
  "activa": true
}
```

### Recepción y cambios de estado (05-025 y 05-026)

Al guardar un reporte nuevo, `POST /api/incidentes/` responde `201`. Un reintento del mismo creador y UUID devuelve `200`. Ambas respuestas incluyen `Location: /api/incidentes/{uuid}/recepcion/` y el estado actual. El creador puede consultar el comprobante privado mediante GET.

```json
{
  "id_incidente": "5eb7b8df-ab17-4eaf-bf89-b3cc0406bda2",
  "fecha_hora": "2026-11-25T10:20:00-05:00",
  "estado": "recibido"
}
```

Con `INCIDENTE_NOTIFICACIONES=true`, `GET /api/incidentes/notificaciones/` devuelve eventos paginados de los reportes propios. Cada evento tiene `id`, `id_incidente`, `estado_anterior`, `estado_nuevo` y `fecha_hora`. Con la opción deshabilitada se devuelve una página vacía. Android presenta estos eventos en **Cambios de estado** de Mis reportes.

### Respuestas de error (05-027)

| Código | Qué debe hacer el cliente | Ejemplo JSON |
|---|---|---|
| `400` | Corregir el campo indicado. | `{"id_categoria":["La categoría ya no está disponible."]}` |
| `401` | Iniciar sesión y volver a intentar. | `{"detail":"La sesión es inválida o ha expirado."}` |
| `403` | Usar una cuenta con el rol requerido. | `{"detail":"Esta operación requiere el rol Administrador."}` |
| `404` | Verificar que el recurso esté disponible para la sesión. | `{"detail":"No encontrado."}` |
| `409` | Consultar el estado actual antes de volver a escribir. | `{"detail":"El incidente no admite esa transición de estado."}` |
| `429` | Esperar antes de reintentar. | `{"detail":"Solicitud limitada."}` |

## 3. Estructura del módulo

Estructura actual del backend:

```text
backend-api/
├── .dockerignore
├── .env.example                      # Variables de entorno de ejemplo
├── Dockerfile
├── manage.py                         # Usa config.settings
├── requirements.txt
├── ruff.toml
├── config/                           # Configuración activa de Django
│   ├── asgi.py
│   ├── settings.py                   # Configuración mediante variables de entorno
│   ├── urls.py
│   └── wsgi.py
├── apps/
│   ├── test_integracion.py
│   ├── usuarios/                     # Autenticación, cuentas, roles y administración
│   │   ├── migrations/
│   │   ├── admin.py
│   │   ├── admin_urls.py
│   │   ├── administracion.py
│   │   ├── authentication.py
│   │   ├── models.py
│   │   ├── permissions.py
│   │   ├── serializers.py
│   │   ├── urls.py
│   │   ├── views.py
│   │   └── test_*.py, tests.py
│   ├── incidentes/                   # Reportes, categorías y moderación
│   │   ├── migrations/
│   │   ├── admin_categorias.py
│   │   ├── fields.py
│   │   ├── fotos.py
│   │   ├── models.py
│   │   ├── permissions.py
│   │   ├── serializers.py
│   │   ├── services.py
│   │   ├── urls.py
│   │   ├── views.py
│   │   └── test_*.py, tests.py
│   └── contenido/                    # Publicaciones preventivas
│       ├── migrations/
│       ├── models.py
│       ├── serializers.py
│       ├── urls.py
│       ├── views.py
│       └── tests.py
└── README.md
```

El comando de gestión del proyecto es `backend-api/manage.py`, que carga `config.settings`. Las carpetas `media/` y los archivos `.env` se crean/configuran localmente o en despliegue; no son parte del código fuente.

---

## 4. Prerrequisitos

| Herramienta | Detalle |
|-------------|---------|
| **Git** | Para clonar y colaborar. |
| **Python y `pip`** | **Python 3.13**, la misma versión que usan el CI y la imagen Docker (ver [sección 8](#8-integración-continua-docker-y-publicación)). Python 3.13 requiere Django 5.1.3 o superior y una versión reciente de `mysqlclient`. Si el equipo fija otra versión, se cambia a la vez aquí, en `backend-ci.yml` y en el `Dockerfile`. Se trabaja siempre dentro de un entorno virtual (`venv`). |
| **MySQL** | Servidor con soporte de datos espaciales (mínimo 8.4). |
| **Driver de MySQL para Python** | `mysqlclient` (requiere las cabeceras de desarrollo de MySQL y un compilador) o `PyMySQL` como alternativa de instalación más simple. Por definir. |
| **GDAL y GEOS** | Librerías de sistema que GeoDjango necesita para el campo `PointField`. Ver instalación en el paso 3 de la guía. |
| **Cliente HTTP** (opcional) | Postman, Insomnia o `curl` para probar los endpoints. |
| **Ruff** | Linter que ejecuta el CI. Se instala con `pip install ruff`. |
| **Docker** (opcional) | Para construir y probar la imagen del backend en local (ver [8.2](#82-imagen-docker)). |

---

## 5. Guía paso a paso del entorno local

1. **Clona el repositorio**

   ```bash
   git clone <URL-del-repositorio>
   cd plataforma-cadeate/backend-api
   git checkout main
   ```

2. **Crea y activa un entorno virtual**

   ```bash
   python -m venv .venv
   source .venv/bin/activate        # Linux/macOS
   .venv\Scripts\activate           # Windows (PowerShell/CMD)
   ```

3. **Instala las librerías de sistema para GeoDjango** (GDAL y GEOS):

   ```bash
   # Ubuntu/Debian
   sudo apt install gdal-bin libgdal-dev libgeos-dev
   # macOS (Homebrew)
   brew install gdal geos
   ```

   En Windows la instalación es menos directa (por ejemplo, con OSGeo4W o Conda); si GeoDjango no encuentra GDAL, hay que indicar la ruta de la librería en la configuración. Esta fricción está registrada en [pendientes](#8-pendientes-de-definir).

4. **Instala las dependencias de Python**

   ```bash
   pip install -r requirements.txt
   ```

5. **Instala y arranca MySQL.** Comprueba que el servicio esté activo en el puerto `3306`.

6. **Crea la base de datos y un usuario dedicado** (no uses `root` desde la aplicación):

   ```sql
   CREATE DATABASE cadeate CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'cadeate_app'@'localhost' IDENTIFIED BY '<contraseña-local>';
   GRANT ALL PRIVILEGES ON cadeate.* TO 'cadeate_app'@'localhost';
   FLUSH PRIVILEGES;
   ```

   Django ejecuta las pruebas en una base temporal (`test_cadeate`), por lo que el usuario necesita permiso para crearla (si no, concede privilegios sobre `test_cadeate.*` también).

7. **Configura las variables de entorno.** Copia el archivo de ejemplo y completa tus valores locales:

   ```bash
   cp .env.example .env
   ```

   Asegúrate de que `.env` esté en `.gitignore`. **Nunca subas credenciales reales.** Consulta la [tabla de variables](#6-variables-de-entorno).

8. **Aplica las migraciones** para crear las tablas:

   ```bash
   python manage.py migrate
   ```

9. **Comprueba los datos iniciales.** Las migraciones cargan los tres roles y las categorías Inundación, Deslizamiento y Colapso de vía.

10. **Crea el primer usuario Administrador** (ver [pendientes](#8-pendientes-de-definir)). Se propone un comando de gestión del proyecto que cree un usuario con rol Administrador:

    ```bash
    python manage.py crear_administrador
    ```

11. **Levanta el servidor de desarrollo:**

    ```bash
    python manage.py runserver            # solo en tu computadora
    python manage.py runserver 0.0.0.0:8000   # accesible desde un teléfono físico en la misma red
    ```

    El servidor queda disponible en `http://localhost:8000`. Agrega `10.0.2.2` (emulador) y la IP de tu computadora (teléfono físico) a `DJANGO_ALLOWED_HOSTS`.

12. **Verifica que responde.** Inicia sesión y consulta `/api/categorias/` con el token Bearer. La respuesta incluye el catálogo inicial instalado por las migraciones.

13. **Conecta la app móvil.** Apunta `API_BASE_URL` de [`mobile-android`](../mobile-android/README.md) a este servidor (`http://10.0.2.2:8000/api/` desde el emulador).

14. **Crea tu rama de trabajo** antes de modificar código:

    ```bash
    git checkout -b feat/backend/<descripcion-corta>
    ```

    Consulta la [convención de ramas y commits](../README.md#6-flujo-de-trabajo-github-flow-y-pull-requests).

> **Cuando cambies un modelo:** genera la migración con `python manage.py makemigrations`, revísala y **comitea el archivo de migración** junto con el cambio. Nunca edites una migración que ya esté fusionada en `main`; crea una nueva.

---

## 6. Variables de entorno

Nombres propuestos para `.env.example` (ajústalos si el equipo decide otros):

| Variable | Descripción | Ejemplo (ficticio) |
|----------|-------------|--------------------|
| `DJANGO_SECRET_KEY` | Clave secreta de Django. Debe ser distinta en cada entorno. | `cambiar-esto` |
| `DJANGO_DEBUG` | Modo de depuración. **`False` en producción.** | `True` (solo local) |
| `DJANGO_ALLOWED_HOSTS` | Hosts permitidos, separados por coma. | `localhost,127.0.0.1,10.0.2.2` |
| `DB_NAME` | Nombre de la base de datos. | `cadeate` |
| `DB_USER` | Usuario de la base de datos. | `cadeate_app` |
| `DB_PASSWORD` | Contraseña del usuario. | `cambiar-esto` |
| `DB_HOST` | Servidor de MySQL. | `localhost` |
| `DB_PORT` | Puerto de MySQL. | `3306` |
| `MEDIA_ROOT` | Carpeta donde se guardan las fotografías. | `./media` |
| `CODIGO_COMUNA` | Código de comuna exigido al registrarse e iniciar sesión. | `cambiar-esto` |
| `INCIDENTE_NOTIFICACIONES` | Habilita el historial de cambios de estado en la API. | `false` |

Estos mismos nombres se usan en el CI (con valores ficticios) y al ejecutar el contenedor Docker. Si `settings.py` empieza a exigir una variable nueva, agrégala a `.env.example` y también al bloque `env:` de `backend-ci.yml` (ver [8.1](#81-qué-ejecuta)).

---

## 7. Pruebas

```bash
ruff check .                                         # linter (también corre en el CI)
python manage.py check                               # configuración de Django (CI)
python manage.py makemigrations --check --dry-run    # falla si falta una migración (CI)
python manage.py test
```

`python manage.py test apps.test_integracion` verifica el flujo de los tres roles con la base de pruebas de MySQL. Cubre registro, asignación de rol, publicación, foto y GPS, reintento por UUID, validación, confirmación de estado y visibilidad comunitaria. Para reproducirlo desde Android, sigue la [prueba con emulador](../mobile-android/README.md#prueba-de-integración-con-android-y-mysql).

Ejecuta estos cuatro comandos antes de abrir un PR: son los mismos que corre el CI, contra un MySQL 8.4 (ver [sección 8](#8-integración-continua-docker-y-publicación)). El `makemigrations --check` falla cuando cambiaste un modelo y olvidaste comitear su migración.

Casos que toda PR del backend debería cubrir cuando toque estas áreas:

- Un UUID repetido **no crea un segundo incidente** y responde con éxito.
- Una gravedad fuera de `Bajo`/`Medio`/`Alto` se rechaza.
- Un usuario sin rol Comité **no puede** validar incidentes; uno sin rol Administrador **no puede** modificar contenido preventivo.
- El `id_validador` se toma del usuario autenticado y no del cuerpo de la petición.
- Las coordenadas fuera de rango se rechazan y MySQL conserva el orden longitud, latitud. Las fotos deben cumplir el formato y tamaño permitidos.
- Las respuestas de lectura no exponen datos personales del reportante.
- Un error interno no expone trazas ni detalles técnicos en la respuesta.

---

## 8. Integración continua, Docker y publicación

El workflow [`backend-ci.yml`](../.github/workflows/backend-ci.yml) se ejecuta en GitHub Actions. La vista general de todos los workflows y las verificaciones obligatorias están en el [README raíz, sección 7](../README.md#7-integración-continua-cicd).

### 8.1 Qué ejecuta

| Job | Cuándo corre | Qué hace |
|-----|--------------|----------|
| `Backend: Lint & Test` | Todo PR hacia `main`, push a `main` que toque `backend-api/` y ejecución manual | `ruff check .`, `manage.py check`, `makemigrations --check --dry-run` y `manage.py test`, contra un MySQL 8.4. |
| `Backend: Docker build` | Igual que el anterior, si este pasó | Construye la imagen con el `Dockerfile`. En un PR solo la construye (valida que compile); en `main` la publica en GHCR. |

Detalles del entorno de CI:

- **MySQL:** servicio `mysql:8.4` con la base `cadeate`. El runner asigna un puerto libre para el servicio. Django crea y borra `test_cadeate`, igual que en local. `DB_HOST` es `127.0.0.1` y no `localhost`, porque con `localhost` el cliente MySQL intenta usar un socket de Unix.
- **Variables de entorno:** los mismos nombres de la [sección 6](#6-variables-de-entorno), con valores ficticios, en el bloque `env:` del job de pruebas. **Si `settings.py` exige una variable nueva, hay que agregarla también a `.env.example` y al `env:` de `backend-ci.yml`**; si no, los tests fallan en el CI aunque pasen en tu equipo.
- **Librerías de sistema:** el CI instala `gdal-bin`, `libgdal-dev` y `libgeos-dev` (GeoDjango, igual que el paso 3 de la [guía local](#5-guía-paso-a-paso-del-entorno-local)) y `libmysqlclient-dev` (para compilar `mysqlclient`). Si el equipo elige `PyMySQL` o descarta GeoDjango, se quitan del workflow y del `Dockerfile`.
- **Versión de Python:** debe ser **la misma** en tres lugares: `python-version` de `backend-ci.yml`, `PYTHON_VERSION` del `Dockerfile` y la sección 4 de este README. Si difieren, los tests pueden pasar con una versión mientras producción corre otra.

### 8.2 Imagen Docker

El `Dockerfile` está en `backend-api/` y tiene dos etapas: una que compila las dependencias y otra, más liviana, que solo contiene lo necesario para ejecutar.

- Parte de `python:3.13-slim` e instala las librerías de ejecución de GDAL y GEOS.
- El contenedor corre como usuario sin privilegios (`appuser`), no como root.
- Arranca con `gunicorn config.wsgi:application`. **`gunicorn` debe estar en `requirements.txt`.**
- `MEDIA_ROOT` es `/app/media` en la configuración predeterminada del contenedor. Las fotografías **deben guardarse en un volumen persistente**, porque el sistema de archivos del contenedor se pierde al recrearlo.
- **No ejecuta migraciones ni `collectstatic` al arrancar.** Las migraciones se corren de forma explícita (ver abajo).
- El `.dockerignore` deja fuera `.git`, `.env`, entornos virtuales, `media/` y cachés. Los secretos nunca deben quedar dentro de la imagen: se pasan como variables de entorno al ejecutar el contenedor.
- La imagen no termina TLS: el HTTPS lo resuelve el servidor web o proxy (sección 2.10). En producción `DJANGO_DEBUG=False` y `DJANGO_ALLOWED_HOSTS` con el dominio real.

Para probarla en tu computadora:

```bash
# Desde la raíz del repositorio
docker build -t cadeate-backend ./backend-api

# Migraciones (una vez, o cada vez que haya migraciones nuevas)
docker run --rm --env-file backend-api/.env cadeate-backend python manage.py migrate

# Servidor
docker run --rm -p 8000:8000 --env-file backend-api/.env -v cadeate_media:/app/media cadeate-backend
```

Dentro del contenedor, `localhost` es el propio contenedor: en `.env` usa `DB_HOST=host.docker.internal` para llegar al MySQL de tu computadora (en Linux, agrega `--add-host=host.docker.internal:host-gateway` al comando).

### 8.3 Publicación de la imagen

Cada push válido a `main` publica la imagen en `ghcr.io/<propietario>/<repositorio>` (en minúsculas) con estas etiquetas:

| Etiqueta | Cuándo se crea |
|----------|----------------|
| `sha-<corto>` | En cada push a `main`. Identifica el commit exacto. |
| `latest` | En cada push a `main`. Apunta al último build publicado. |

En un entorno real conviene desplegar una etiqueta `sha-<corto>` fija y no `latest`, para saber siempre qué código corre.

El paquete en GHCR nace **privado**. Si el servidor que lo despliega lo descarga sin autenticarse, hay que hacerlo público desde la configuración del paquete, o autenticar el servidor con un token.

### 8.4 Lo que el CI no cubre todavía

- **Despliegue automático** del backend: hoy el CI solo construye y publica la imagen.
- **Migraciones en el despliegue:** quien despliega debe ejecutarlas de forma explícita antes de iniciar la nueva versión.
- **Servir fotografías y archivos estáticos:** lo resuelve el servidor web, no Django ni la imagen (sección 2.7).
