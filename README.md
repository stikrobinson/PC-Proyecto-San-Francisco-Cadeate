# Proyecto San Francisco de Cadeate.

Aplicación móvil comunitaria para el **reporte y gestión inicial de incidentes** en la comuna **San Francisco de Cadeate** (parroquia Manglaralto, Santa Elena, Ecuador).

Proyecto de **Vinculación con la Comunidad** de la Escuela Superior Politécnica del Litoral (ESPOL).

---

## Tabla de contenidos

1. [Descripción del proyecto](#1-descripción-del-proyecto)
2. [Arquitectura y tecnologías](#2-arquitectura-y-tecnologías)
3. [Estructura del repositorio](#3-estructura-del-repositorio)
4. [Prerrequisitos y entorno local](#4-prerrequisitos-y-entorno-local)
5. [Convención de commits](#5-convención-de-commits-conventional-commits)
6. [Flujo de trabajo y Pull Requests](#6-flujo-de-trabajo-github-flow-y-pull-requests)
7. [Integración continua (CI/CD) y versionado](#7-integración-continua-cicd-y-versionado)
8. [Changelog](#8-changelog)

---

## 1. Descripción del proyecto

### 1.1 Contexto y problema

La comuna cuenta con un grupo comunitario de **Gestión de Riesgos** que se encuentra en proceso de reorganización y no dispone de procedimientos estructurados para registrar y dar seguimiento a los incidentes. A partir de entrevistas y un conversatorio con cuatro integrantes del grupo (mayores de 50 años) se identificó que:

- La coordinación se realiza casi exclusivamente por **WhatsApp** (mensajes y llamadas), por lo que la información queda dispersa entre conversaciones y es difícil de consultar o de reportar después a las autoridades.
- No existe un procedimiento estandarizado para documentar **fotografías, ubicación, fecha y hora** de un evento.
- El acceso a internet existe pero **no siempre es estable**.
- Todos los participantes usan **Android** y tienen alfabetización digital básica; hay hogares con adultos mayores y personas con discapacidad, por lo que la solución debe ser sencilla y accesible.
- Nadie conoce ni usa **EVIN** (Evaluación Inicial de Necesidades), la plataforma oficial de la Secretaría Nacional de Gestión de Riesgos, que además está pensada para personal autorizado e instituciones, no para reporte ciudadano.

### 1.2 Objetivo

Facilitar el **registro, organización y comunicación inicial** de incidentes relacionados con la gestión de riesgos dentro de la comuna, mediante una aplicación móvil simple, accesible y que funcione sin conexión.

La aplicación **no reemplaza** a EVIN ni a las herramientas oficiales (DD-02): es un mecanismo comunitario de recolección temprana de información que apoya las acciones posteriores de atención y evaluación.

### 1.3 Alcance de la primera versión

#### Requerimientos funcionales

| ID | Funcionalidad |
|----|---------------|
| RF-01 | Registrar incidentes con fotografía, ubicación GPS y descripción. |
| RF-02 | Capturar automáticamente fecha y hora del reporte. |
| RF-03 | Funcionar sin conexión a internet (almacenamiento local). |
| RF-04 | Sincronizar automáticamente los reportes al recuperar conectividad. |
| RF-05 | Visualizar incidentes registrados por el usuario o la comunidad, según permisos. |
| RF-06 | Compartir reportes por WhatsApp. |
| RF-07 | Consultar información preventiva sobre gestión de riesgos. |
| RF-08 | Registrar gravedad y presencia de grupos vulnerables para priorizar la atención. |

#### Requerimientos no funcionales

| ID | Requisito No Funcional |
|----|------------------------|
| RNF-01 | Ofrecer una interfaz sencilla e intuitiva para usuarios con conocimientos básicos en dispositivos móviles. |
| RNF-02 | Ser compatible con dispositivos Android en su primera versión. |
| RNF-03 | Mantener el consumo de datos móviles al mínimo posible. |
| RNF-04 | Incorporar principios básicos de accesibilidad para facilitar su uso por adultos mayores y personas con discapacidad. |
| RNF-05 | Incluir un tutorial básico que permita orientar a los usuarios durante su primer uso. |

### 1.4 Actores

| Actor | Qué puede hacer |
|-------|-----------------|
| **Ciudadano** | Registrar incidentes, ver los reportes a los que tenga acceso, consultar contenido preventivo y compartir reportes por WhatsApp. |
| **Miembro del Comité de Gestión de Riesgos** | Todo lo del ciudadano, más revisar, validar o rechazar incidentes, ajustar su gravedad/prioridad (Bajo, Medio, Alto) y actualizar su estado. |
| **Administrador** | Gestionar usuarios autorizados, categorías de incidentes y contenido preventivo, y mantener la configuración del sistema. |

### 1.5 Decisiones de diseño 

| ID | Decisión de Diseño |
|----|-------------------|
| DD-01 | Dirigir la aplicación principalmente a los habitantes autorizados de la comuna y al grupo local de Gestión de Riesgos (Enfoque comunitario). |
| DD-02 | Diseñar la propuesta como complemento a la plataforma oficial EVIN para facilitar el registro inicial de incidentes dentro de la comunidad. |
| DD-03 | Implementar un proceso de reporte simplificado mediante botones grandes, opciones predeterminadas y mínimo ingreso manual de texto. |
| DD-04 | Capturar automáticamente la fecha, hora y ubicación GPS del incidente para reducir errores en el registro. |
| DD-05 | Garantizar el almacenamiento local de reportes sin conexión a internet y su sincronización automática al recuperar conectividad. |
| DD-06 | Permitir compartir reportes a través de WhatsApp para integrarse con la herramienta de comunicación actual de la comunidad. |
| DD-07 | Incluir indicadores de nivel de gravedad y presencia de grupos vulnerables para priorizar la atención de incidentes. |
| DD-08 | Desarrollar la primera versión exclusivamente para dispositivos Android, según los hallazgos del levantamiento de información. |

---

## 2. Arquitectura y tecnologías

![Arquitectura del sistema](https://lh3.googleusercontent.com/rd-d/ALs6j_Febf95dMrfqPe1N1JEpcVUh37p5gnTs0wfM3ic_f4Z7WZ42bdPwZgA5YS70spBILVTbbNKM2rVUqC7Nn2t7Vd2A6gilKLGTnRy4XX1Yguyk5jKQcwD-IGhWnYpkm2Qle7_TrjYBaAJZSvGJBpciucW3HWIoC3tgebZT0bguRDOmtTwWr7ghizCcQBEBA9vE_XC77Tb9WAelEErJ_4QSEkWfB2Q_XvMY6Gn2arRuddV8izLxP1CO2HEfg0ATp6grcmcv10lwzIiBLGsk-zWirrJR18ajMQwpwzJEBnYggnr6WSHuSts_JWZ3dzObd_3dAFT1jJIIwlNCPbHWIoKaDMxc41aP-Fo0SE1qDxyB5fyhL8ADC-jJerOP4XWRwHSb-OAeP5tXSUapFAyafbrAMxadXHkigZNFLBAMS725C0xb5oZVR5BiTzGyNmfk_B-ZIPkjlX7eNEyvD5mAUFNcoy0JQUUAp-2unZknSphuftNLL9UA1biKEHRmSdo4pge7e18FNzGKCWuCdDRRcGdB3vITe7m__9-_q0S7k6GFeyeqBXzRkY0sQCTdWLvUpm_Xt1dOvVW1hIh_VoSNvK3eyVKo9e01VH_sk5h-AN8sFcLVElD2rkicfKvFTV3O6RHFVjuLJhuaexnOwZ9aiZ3v7k1H66TEk8sogwgRoqd2RzRYC-si0kEB60OIIpZeaDFl-Vkr97VUOxah0O9jf-BXSdLgB6iJmiClwQ3XRtgipXxrQbUHFygo5BTBbMC7XMtbQlliOcb7SmDP1L6TkhDg1_wiuITxl6l6fE7KT9e9nwwqy5ERllhWz9W58I_pRgvk65bO51C87BsnW-gsiNfsN_X3oQTQvU5Lg2xYhzlHaEUuTO2rla4iX7D5ZiCHxgc6TI1Hae3poDgSHPhBvtZtoHF-vnd77-X7n0S-wqLehQ6xfUaJADNlH-rElF4xqGpidQ-ZI7htYsfceeA89QeULRi_rcXvc_tRHFRr-84YDjvq5coIH7mufZye66Co-8lNqd8TQ9KObXp0ns56oha0oHh2CSdMDdIQoPvoPf3dUCgGsBnnrBoZZ0vxf3wQo_-pL5MXdRG8OwifdH0mymuBISmNqjuAPpsudUevf4JhCxmh_mWtJZclWCuh85qpeiDPEluHwA3Juy1LSAfaXcHuYqxSS9uADtt3Bivof9nlHcpK-xbwP3KD21h76DCs3vHj3s4--5Wvj6pvyahhSUR7ar9FD-JAAKgLn15HNr9hLrpeGjaVV23Kek=w1366-h651?auditContext=prefetch)

| Componente | Tecnología | Propósito |
|------------|------------|-----------|
| Aplicación móvil | Android Studio + Kotlin | App nativa con acceso directo a GPS, cámara y almacenamiento. |
| Arquitectura móvil | Arquitectura por capas | Separar intexrfaz, lógica y acceso a datos. |
| Base de datos local | Room | Almacenar incidentes en modo offline. |
| Comunicación | API REST + HTTPS + JSON | Intercambio entre app y servidor. |
| Backend | Django| Lógica de negocio y servicios REST. |
| Base de datos central | MySQL | Usuarios, incidentes y contenido preventivo; `ubicacion` como `POINT`. |
| IDE backend | VSCode| Desarrollo del servidor. |
| Control de versiones | Git y GitHub | Código fuente y trabajo colaborativo. |
| Integración continua | GitHub Actions | Verificaciones automáticas, imagen Docker del backend y compilación de la app (ver [sección 7](#7-integración-continua-cicd-y-versionado)). |
| Contenedores | Docker + GHCR | Empaquetado y publicación de la imagen del backend. |

### Modelo de datos

![Modelo lógico de la base de datos](https://lh3.googleusercontent.com/rd-d/ALs6j_FANEHPi0tlVACmW-Q5a9-zqwamy0_PbRobSoyR7PXGXNQLm5eleKORAT-cAeiiv4dc75oBGx5eOWvSgn5ZRdQJ-rkb88Pledq1DEhw0Tcj8Hiqtt1YeZbs_bEuyOZVoeQ-A5oAOh_W1727b7JyWEPn6w_ZMwx48NsYGx-6Dj1j-U7ZnZ_jCxbU1Wn1ZzUqTTjCtftxOsNVynQdPkD6sIfX7GdrXJjgey79K3PfkO-DuYtDgHYsSk0JqwEfgH_eQyiffJoiq4RVP3UZFPBZ6R-mJbhuqTOs3AhKRGk17qQzF4lXxsB0fHHf6daX63miYX7OiXTOHAszTEVv0OEvwL3CgYSz9Fhrytnlw26T29vjC_TDHO3Pno8JFJbAryfExm8VwXrL5z72h4YOkmmMgfENOBHl6A5gy39ApGXvBRVP2FMrv-UBZvPy1EeyFMs7nq4AoSConsd8y_7L0YUhGkkOscs6RrQeF1hcIa6X2XAb1dxZiiuc1aSOZ4YuOrG_CpgatoTziRMBqORsRTLcdcVM84CBDdh1xKB1VA8Upn6mYiMj43b0clSrADJN-brvoMUnsA2tbUm78zg47QYl7esPfp4KXXtL7vSiDSro33Ifa6af8SUGfzLU9XC7cw937R1sp3mhZRGrtrS_iAgilbqnV7a_Wu2VGOjCpCl4a1nu3c2Ca9hCbl1cp85tSNole4FeggJ7iCJW28yj83s-d9BrLgmPZ4VzEvpONn6nybRQNHxsaR3ycAi1qpCWuYB64YH42sasw40lf52n2B2hzEOv1SOX1_uWLYRoY44xUoeaxwqjauwA0vi93wlwrFEeVeUWyZt0j4ZvXI6CzQ5YyGQjOJgXZqbP-_BrABym7-3d6WMf3aKp_CAx_t5mSIKpuOV7f-dgOwvAeNtZOWTcJj8kIh1F5qBnATJD9JaywCYWC7xHMoJ4gQKcotWyUmp7CrNvVuz5lddrlKpz31a4XKeFQ8MmCZ81td0g0EDSjxOS79QKYoXqSGxBL7XpFoW6VobqRJ5jAEw5hyQ5hrMLEZOUkDKvwHZUcsKvVR-6DXSnjSnRu_hbe5EtOhYK6hnaQbmgIldxD0WkNJbxbLgEQOucYUJIL1xq3GiJ8Cr7Y_nm4xtnW1mQI5xjWoMqWsyjyGBonlBjh4E3HAEsDSoy3qGotlEWF4Mbuss7cCyv4JTeiiQ-hw4s4ViLH7SLBeeSLCCCmZwt1dY5ldvTnLq6ofUmatkT5q6hqJVEOh7q7F2Nr0ur94HMP9M=w1366-h651?auditContext=forDisplay)

Tablas definidas en el diccionario de datos de la ficha: `rol`, `usuario`, `categoria_incidente`, `incidente` y `contenido_preventivo`.

Puntos a tener presentes:

- `incidente.id_incidente` es `CHAR(36)` (UUID generado en la app).
- `incidente.ubicacion` es `POINT NOT NULL` (motor espacial de MySQL).
- La foto no se guarda en la tabla: se guarda la referencia en `foto_ruta`.
- El login rápido usa `usuario.telefono` más `codigo_comuna`; el código de comuna **no es una contraseña**.

### Seguridad 

| Área | Medida Definida | Descripción |
| :--- | :--- | :--- |
| **Identificación** | Registro inicial simplificado del usuario | Permite registrar al usuario una única vez recopilando su nombre completo, teléfono y código de comuna. |
| **Acceso** | Sesión persistente para evitar identificaciones repetitivas | La sesión permanece iniciada localmente en el dispositivo para no solicitar credenciales en cada apertura. |
| **Roles** | Ciudadano, Comité y Administrador | Definición formal de los 3 niveles de usuario dentro del sistema. |
| **Autorización** | Verificación de permisos en el backend | Las reglas de acceso y autorizaciones de operaciones se evalúan estrictamente en el servidor, no solo en la interfaz móvil. |
| **Comunicación** | Uso obligatorio de HTTPS | Transmisión cifrada (TLS/SSL) de todos los datos (fotos, ubicación, datos de usuario, incidentes y sesión) hacia la API REST. |
| **API REST** | Validación de identidad, permisos y datos recibidos | Filtrado y sanitización de todo dato entrante (teléfono, UUID, categoría, gravedad, coordenadas, tamaño/formato de imagen). |
| **Datos offline** | Almacenamiento dentro del espacio privado de la aplicación | Los incidentes guardados en SQLite sin conexión permanecen restringidos al almacenamiento privado en Android. |
| **Fotografías** | Almacenamiento controlado y transmisión mediante HTTPS | Las imágenes se envían cifradas, se validan en el backend (formato/tamaño) y en la base de datos se guarda únicamente su ruta/referencia. |
| **Ubicación** | Captura únicamente durante las funcionalidades que la requieran | El acceso GPS se activa exclusivamente al momento de registrar un incidente (sin rastreo o seguimiento permanente). |
| **Permisos Android** | Solicitud únicamente de los permisos necesarios | Enfoque de permisos mínimos (cámara, ubicación, internet, notificaciones) explicados y solicitados solo al usarse la función. |
| **Base de datos** | Acceso exclusivamente mediante el backend | La app móvil nunca se conecta directamente a MySQL; el servidor intermediario gestiona y valida las operaciones. |
| **Credenciales técnicas** | Almacenamiento separado del código fuente | Claves de API, secretos de sesión y credenciales de BD se gestionan fuera del repositorio mediante variables de entorno. En el CI, un escaneo automático de secretos lo verifica en cada PR (ver [7.4](#74-seguridad-en-el-ci)). |
| **Sincronización** | UUID único, reintentos controlados y confirmación del servidor | Asignación de un UUID de 36 caracteres en la app para evitar duplicados técnicos durante los reintentos automáticos offline-to-online. |
| **Privacidad** | Recopilación y exposición mínima de información | Recolección exclusiva de datos necesarios y ocultamiento de datos personales del denunciante al mostrar reportes comunitarios. |
| **WhatsApp** | Compartición voluntaria sin acceso a credenciales externas | Se usa la app instalada vía Intent de Android tras confirmación explícita del usuario, sin almacenar ni pedir credenciales de WhatsApp. |
| **Errores** | Mensajes comprensibles sin exposición de información interna | Interfaz con mensajes claros y orientativos para el usuario, omitiendo consultas SQL, trazas de error o detalles internos del servidor. |

---

## 3. Estructura del repositorio

Monorepo con una carpeta por componente:

```text
plataforma-cadeate/
├── README.md              # Este archivo: visión general y reglas de colaboración
├── CHANGELOG.md           # Historial de cambios del proyecto
├── .github/
│   └── workflows/
│       ├── backend-ci.yml # CI del backend: lint, tests con MySQL, imagen Docker, release
│       ├── android-ci.yml # CI de la app: tests unitarios, lint, AAB, release
│       └── security.yml   # Escaneo de secretos (Gitleaks) y auditoría de dependencias
├── mobile-android/        # Frontend: app Android (Kotlin, arquitectura por capas, Room)
│   └── README.md
├── backend-api/           # Backend: API REST (Django, MySQL)
│   ├── Dockerfile         # Imagen del backend (publicada en GHCR por el CI)
│   ├── .dockerignore
│   └── README.md
```

Cada subproyecto tiene su propio `README.md`, que debe contener:

1. **Decisiones de diseño relevantes** para ese componente, alineadas con las actividades planificadas.
2. **Prerrequisitos del sistema** (herramientas y versiones).
3. **Guía paso a paso** para levantar el entorno local.
4. **Integración continua y publicación** del componente (qué ejecuta el CI y qué se necesita para que pase).

| README | Decisiones de diseño que debe cubrir |
|--------|--------------------------------------------------------|
| `mobile-android/` | Descripción de arquitectura por capas; esquema Room y estados `pendiente`/`sincronizado`; módulo de sincronización y detección de conectividad; generación de UUID; captura de GPS y cámara; manejo de permisos y de su rechazo; almacenamiento privado de datos y sesión; compartir por WhatsApp; accesibilidad y tutorial inicial. |
| `backend-api/` | Endpoints (usuarios, incidentes, categorías, contenido preventivo); control de acceso por rol; reglas de negocio y validaciones; idempotencia de la sincronización por UUID; esquema MySQL con `POINT`; almacenamiento de fotografías por referencia; manejo de errores; configuración mediante variables de entorno. |

---

## 4. Prerrequisitos y entorno local

Visión general; el detalle paso a paso está en el README de cada subproyecto.

**Herramientas comunes**

- Git y una cuenta de GitHub con acceso al repositorio.

**Para `mobile-android/`**

- Android Studio, Kotlin, JDK 17 (el mismo que usa el CI) y un dispositivo físico o emulador Android.
- Guía completa: [`mobile-android/README.md`](mobile-android/README.md).

**Para `backend-api/`**

- VSCode, Python 3.13 (la misma versión que usan el CI y la imagen Docker), Django junto al Django Rest Framework.
- Una instancia de MySQL 8.x con soporte de datos espaciales.
- Docker (opcional), para construir y probar la imagen del backend.
- Guía completa: [`backend-api/README.md`](backend-api/README.md).

**Inicio rápido**

```bash
git clone <URL-del-repositorio>
cd PC-Proyecto-San-Francisco-Cadeate

# 1. Backend: sigue backend-api/README.md
# 2. App móvil: sigue mobile-android/README.md
```

**Regla sobre credenciales:** no se suben al repositorio credenciales de base de datos, claves de servicios externos, secretos de sesión ni credenciales administrativas. Se configuran con variables de entorno o equivalentes; el repositorio solo puede incluir archivos de ejemplo (por ejemplo `.env.example`) con valores ficticios. El CI revisa el historial completo en busca de secretos (ver [7.4](#74-seguridad-en-el-ci)).

---

## 5. Convención de commits (Conventional Commits)

Usamos [Conventional Commits 1.0.0](https://www.conventionalcommits.org/es/v1.0.0/). Esto mantiene un historial legible y permite armar el `CHANGELOG.md` a partir de los commits.

### Formato

```text
<tipo>(<alcance>): <descripción>

[cuerpo opcional]

[pie opcional]
```

### Tipos

| Tipo | Cuándo usarlo |
|------|---------------|
| `feat` | Nueva funcionalidad. |
| `fix` | Corrección de un error. |
| `docs` | Cambios solo de documentación. |
| `style` | Formato que no cambia el comportamiento (espacios, indentación). |
| `refactor` | Reestructura de código sin cambiar su comportamiento. |
| `perf` | Mejora de rendimiento. |
| `test` | Pruebas nuevas o corregidas. |
| `build` | Dependencias, Gradle/Maven, configuración de compilación. |
| `ci` | Configuración de integración continua. |
| `chore` | Tareas de mantenimiento que no tocan código de producción. |
| `revert` | Revierte un commit anterior. |

### Alcances

| Alcance | Aplica a |
|---------|----------|
| `mobile` | Cambios en `mobile-android/`. |
| `backend` | Cambios en `backend-api/`. |
| `docs` | Cambios en `docs/` o en documentación general. |
| `repo` | Configuración del repositorio, `.github/`, `.gitignore`, etc. |

### Reglas

- El tipo y el alcance van en minúsculas y en inglés; la **descripción va en español**, en modo imperativo, sin punto final y de máximo ~72 caracteres.
- Un commit = un cambio lógico. Si tocas `mobile` y `backend`, haz commits separados.
- Cuando aplique, referencia el requerimiento o regla en la descripción o el pie (`RF-04`, `RN-22`, `CU-02`) y el issue (`Refs #12`, `Closes #12`).
- Los **cambios que rompen compatibilidad** (por ejemplo, un cambio en el contrato de la API) se marcan con `!` después del alcance o con un pie `BREAKING CHANGE:`.
- Los workflows de `.github/workflows/` y el `Dockerfile` llevan tipo `ci` y alcance `repo`; el `Dockerfile` del backend, si el cambio afecta solo a la imagen, puede usar `build(backend)`.

### Ejemplos

```text
feat(mobile): agrega captura automática de ubicación GPS al registrar incidente
fix(backend): rechaza niveles de gravedad fuera de bajo, medio y alto
feat(backend): ignora reintentos de sincronización con UUID ya existente (RN-22)
refactor(mobile): separa el módulo de sincronización del controlador de incidentes
docs(repo): documenta el proceso de apertura de pull requests
build(backend): agrega gunicorn a las dependencias del backend
ci(repo): agrega el workflow de escaneo de secretos con Gitleaks
```

Con cuerpo, pie y cambio incompatible:

```text
feat(backend)!: cambia el formato de ubicación en el endpoint de incidentes

La ubicación se envía como latitud y longitud separadas en lugar de un
solo campo de texto, para validar rangos antes de guardar el POINT.

BREAKING CHANGE: la app móvil debe enviar `latitud` y `longitud`.
Refs #34
```

---

## 6. Flujo de trabajo: GitHub Flow y Pull Requests

Usamos **GitHub Flow**: una sola rama de larga vida (`main`) y ramas cortas por cada cambio que se integran mediante Pull Request.

### 6.1 Principios

- `main` siempre contiene código estable. **Nadie hace push directo a `main`.**
- Todo cambio nace en una rama propia creada desde `main` y vuelve a `main` solo por Pull Request.
- Las ramas son cortas y con un solo propósito; se eliminan al fusionarse.

### 6.2 Convención de nombres de ramas

```text
<tipo>/<alcance>/<descripcion-corta-en-kebab-case>
```

- `tipo`: los mismos tipos de Conventional Commits (`feat`, `fix`, `docs`, `refactor`, `test`, `build`, `ci`, `chore`...).
- `alcance`: `mobile`, `backend`, `docs` o `repo`.
- Descripción en minúsculas, separada por guiones, sin tildes ni espacios. Si hay issue, puede anteponerse su número.

| Rama | Qué hace |
|------|----------|
| `feat/mobile/registro-incidente` | Pantalla de registro de incidentes (CU-01). |
| `feat/backend/sincronizacion-uuid` | Endpoint de sincronización idempotente (CU-02). |
| `fix/backend/validacion-gravedad` | Corrige la validación de gravedad. |
| `docs/repo/guia-pull-requests` | Documentación del proceso de PR. |
| `feat/mobile/12-compartir-whatsapp` | Variante con número de issue (#12). |
| `ci/repo/escaneo-de-secretos` | Cambios en los workflows de GitHub Actions. |

### 6.3 Proceso paso a paso

1. **Actualiza `main` y crea tu rama.**

   ```bash
   git checkout main
   git pull origin main
   git checkout -b feat/mobile/registro-incidente
   ```

2. **Trabaja con commits pequeños** que sigan [Conventional Commits](#5-convención-de-commits-conventional-commits).

3. **Sube la rama con frecuencia.**

   ```bash
   git push -u origin feat/mobile/registro-incidente
   ```

4. **Abre el Pull Request hacia `main`.** Puedes abrirlo como *Draft* desde temprano para recibir feedback.
   - **El título del PR sigue Conventional Commits** (por ejemplo `feat(mobile): agrega registro de incidentes con foto y GPS`), porque se usará como mensaje del commit final.
   - En la descripción incluye: qué cambia y por qué, requerimientos/casos de uso relacionados (`RF-01`, `CU-01`), cómo probarlo, capturas si hay cambios de interfaz, y `Closes #N` si resuelve un issue.
   - Al abrir el PR se ejecutan solas las [verificaciones automáticas](#72-verificaciones-obligatorias-en-pull-requests). Antes de pedir revisión, deben estar en verde; si fallan, corrígelas con nuevos commits.

5. **Solicita revisión** (ver reglas abajo) y marca el PR como *Ready for review*.

6. **Atiende los comentarios** con nuevos commits en la misma rama. Responde y resuelve cada conversación.

7. **Con la aprobación requerida y las verificaciones en verde, fusiona** usando **Squash and merge**, para que `main` conserve un commit por cambio con un mensaje en formato Conventional Commits.

8. **Elimina la rama** y actualiza tu `main` local. Si el cambio debe constar en el historial de versiones, añade la entrada en el [`CHANGELOG.md`](CHANGELOG.md).

### 6.4 Reglas de revisión

- **Todo PR debe ser aprobado por al menos una persona distinta a quien lo escribió.** Nadie aprueba su propio PR.
- **De preferencia, el revisor es alguien que trabaje en la misma área** (si el PR toca `mobile-android/`, que lo revise quien trabaja en el frontend; si toca `backend-api/`, quien trabaja en el backend). Así la revisión puede evaluar el diseño y no solo la sintaxis.
- Si un PR toca ambos componentes, conviene que lo revise una persona de cada área; lo ideal es dividirlo en dos PR.
- El revisor verifica como mínimo:
  - que el cambio cumple lo descrito y los requerimientos, reglas de negocio y decisiones de diseño de la ficha técnica;
  - que no se incluyen credenciales ni configuraciones sensibles;
  - que el backend valida los datos y permisos y no confía en lo que envía la app;
  - que los commits y el título del PR siguen la convención;
  - que las verificaciones automáticas están en verde (una aprobación no sustituye un check en rojo);
  - que el README o el CHANGELOG se actualizaron si corresponde.
- Si el autor sube nuevos cambios después de una aprobación, debe volver a pedir revisión.

### 6.5 Protección de `main` 

En *Settings → Branches → Branch protection rules* para `main`:

- Requerir Pull Request antes de fusionar (sin push directo).
- Requerir **al menos 1 aprobación**.
- Descartar aprobaciones antiguas cuando se suben nuevos commits.
- Requerir que pasen las verificaciones automáticas listadas en [7.2](#72-verificaciones-obligatorias-en-pull-requests) (*Require status checks to pass before merging*).
- Permitir solo *Squash merge* y borrar automáticamente las ramas fusionadas.

---

## 7. Integración continua (CI/CD) y versionado

La integración continua usa **GitHub Actions**. Los workflows están en `.github/workflows/`. El detalle de cada componente está en la última sección de su README ([`mobile-android`](mobile-android/README.md#7-integración-continua-y-publicación), [`backend-api`](backend-api/README.md#8-integración-continua-docker-y-publicación)).

### 7.1 Workflows

| Archivo | Se ejecuta cuando | Qué hace |
|---------|-------------------|----------|
| `backend-ci.yml` | Todo PR hacia `main`; push a `main` que toque `backend-api/`; tags `backend-v*` | Ruff, `manage.py check`, verificación de migraciones y tests contra MySQL 8.4. Luego construye la imagen Docker; fuera de los PR la publica en GHCR. En tags crea el GitHub Release. |
| `android-ci.yml` | Todo PR hacia `main`; push a `main` que toque `mobile-android/`; tags `android-v*` | Tests unitarios y Android Lint. En `main` y tags genera el AAB sin firmar como artefacto. En tags crea el GitHub Release. |
| `security.yml` | Push y PR a `main`; además, cada lunes | Escaneo de secretos con Gitleaks y auditoría de dependencias del backend con `pip-audit`. |

Los workflows de PR no filtran por carpeta a propósito: así los checks obligatorios siempre se ejecutan y ningún PR queda esperando un check que nunca corre.

### 7.2 Verificaciones obligatorias en Pull Requests

Estos son los nombres que aparecen en *Settings → Branches → Require status checks*:

| Check | Workflow | Qué valida |
|-------|----------|------------|
| `Backend: Lint & Test` | `backend-ci.yml` | Estilo, configuración, migraciones al día y pruebas del backend. |
| `Backend: Docker build` | `backend-ci.yml` | Que la imagen Docker compile (en PR no se publica). |
| `Android: Lint & Test` | `android-ci.yml` | Pruebas unitarias y Android Lint. |
| `Escaneo de secretos (Gitleaks)` | `security.yml` | Que no haya credenciales en el historial. |

La `Auditoría de dependencias (backend)` informa, pero no es obligatoria: puede fallar por una vulnerabilidad nueva publicada sin relación con el PR. Si falla, el equipo decide cuándo actualizar la dependencia.

Un PR con un check en rojo no se fusiona. Si falla por algo ajeno al cambio, se corrige en otro PR y luego se actualiza la rama.

### 7.3 Versionado y publicación

Cada componente se versiona de forma independiente con [versionado semántico](https://semver.org/lang/es/), usando tags con prefijo:

| Componente | Tag | Resultado |
|------------|-----|-----------|
| Backend | `backend-v1.2.0` | Imagen `ghcr.io/<propietario>/<repositorio>:1.2.0` (más `latest` y `sha-<corto>`) y GitHub Release «Backend 1.2.0». |
| Android | `android-v1.2.0` | AAB como artefacto del workflow (30 días), con `versionName` `1.2.0`, y GitHub Release «Android 1.2.0». |

Para publicar una versión, después de fusionar los cambios en `main`:

```bash
git checkout main
git pull origin main
git tag backend-v1.2.0            # o android-v1.2.0
git push origin backend-v1.2.0
```

Reglas:

- El tag se crea **siempre sobre `main`**, nunca sobre una rama de trabajo.
- Un tag con guion (`android-v1.3.0-beta.1`) se publica como **pre-release**.
- Las notas del release se generan solas a partir de los PR fusionados desde el tag anterior **del mismo componente**. Por eso importa que el título de cada PR siga Conventional Commits (sección 6.3).
- **Un tag publicado no se mueve ni se reutiliza.** Si una versión salió mal, se corrige con otro PR y se publica un tag nuevo.
- En Android, el `versionCode` es el total de commits de `main`; por eso no se reescribe su historial.

### 7.4 Seguridad en el CI

- **Gitleaks** revisa el historial completo en cada push y PR. Si detecta una credencial real, **hay que rotarla de inmediato** (cambiarla en el servicio que la emitió): borrarla del código no basta, porque sigue en el historial de Git. Después se avisa al equipo.
- Un falso positivo (por ejemplo, un valor de ejemplo) se declara en un archivo `.gitleaks.toml` con una lista de excepciones, que debe pasar por revisión de PR.
- **`pip-audit`** revisa las dependencias del backend contra vulnerabilidades conocidas, también cada lunes aunque no haya commits.
- Se recomienda activar *Secret scanning* y *Push protection* en *Settings → Code security*, que bloquean el push antes de que el secreto llegue al repositorio. En repositorios privados puede requerir GitHub Advanced Security.
- Los workflows no necesitan *secrets* propios: usan solo el `GITHUB_TOKEN` automático, con los permisos mínimos que cada job declara.

### 7.5 Configuración requerida en GitHub

Lista de verificación para quien administra el repositorio:

- [ ] *Settings → Secrets and variables → Actions → Variables*: crear `API_BASE_URL` con la URL **HTTPS** de la API, para los builds de Android. Sin ella se usa una URL de relleno y el AAB no sirve contra un servidor real.
- [ ] *Settings → Branches*: proteger `main` con los checks de [7.2](#72-verificaciones-obligatorias-en-pull-requests) (los checks aparecen en la lista solo después de haberse ejecutado al menos una vez).
- [ ] *Settings → Code security*: activar *Secret scanning* y *Push protection*.
- [ ] *Settings → Actions → General → Workflow permissions*: si el repositorio está en una organización, comprobar que no restrinja los permisos que los workflows declaran (`packages: write` y `contents: write`).
- [ ] *Packages*: tras la primera publicación, revisar la visibilidad del paquete de la imagen del backend (nace privado).

### 7.6 Lo que todavía no cubre el CI

- **Firma del AAB y publicación en Play Store.** El AAB sale sin firmar.
- **Despliegue automático del backend.** Hoy solo se construye y publica la imagen.
- **Pruebas instrumentadas de Android**, que requieren emulador.
- **`CHANGELOG.md`:** se actualiza a mano (sección 8). Los GitHub Releases traen solo la lista automática de PR.

---

## 8. Changelog

El historial de cambios vive en [`CHANGELOG.md`](CHANGELOG.md) en la raíz, con formato [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y versionado semántico. Como cada componente tiene su propia versión (ver [7.3](#73-versionado-y-publicación)), **cada versión indica el componente en su encabezado** (`mobile` o `backend`) y usa el mismo número que el tag.

El `CHANGELOG.md` y los GitHub Releases cumplen funciones distintas: el release trae la lista automática de PR de esa versión; el changelog es el resumen redactado para personas, que se actualiza en el PR que introduce el cambio (paso 8 de la [sección 6.3](#63-proceso-paso-a-paso)).

```markdown
# Changelog

Todos los cambios relevantes de este proyecto se documentan en este archivo.
Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/)
y versionado según [SemVer](https://semver.org/lang/es/).

## [Sin publicar]

## [backend 1.1.0] - AAAA-MM-DD

### Añadido
- endpoint de sincronización idempotente por UUID (RN-22).

### Cambiado
### Corregido
### Eliminado

## [mobile 1.1.0] - AAAA-MM-DD

### Añadido
- registro de incidentes con foto, GPS y descripción (RF-01).

### Cambiado
### Corregido
### Eliminado
```

---