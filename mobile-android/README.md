# mobile-android

Aplicación **Android nativa en Kotlin** de la Plataforma Cadeate, con **arquitectura por capas** y base de datos local con **Room**. Permite a los habitantes de la comuna San Francisco de Cadeate registrar incidentes con foto, GPS y descripción **incluso sin conexión**, y sincronizarlos con el backend cuando vuelve el internet.


## Contenido

1. [Alcance de este componente](#1-alcance-de-este-componente)
2. [Decisiones de diseño](#2-decisiones-de-diseño)
3. [Estructura del módulo](#3-estructura-del-módulo)
4. [Prerrequisitos](#4-prerrequisitos)
5. [Guía paso a paso del entorno local](#5-guía-paso-a-paso-del-entorno-local)
6. [Pruebas y verificación manual](#6-pruebas-y-verificación-manual)
7. [Integración continua y publicación](#7-integración-continua-y-publicación)


---

## 1. Alcance de este componente

| Responsabilidad | Referencia |
|---------------------------|------------|
| Formulario de registro con foto, GPS, descripción, categoría, gravedad; fecha y hora automáticas. | RF-01, RF-02, CU-01 |
| Guardar reportes en la base local (Room) sin conexión. | RF-03, CU-01 |
| Detectar conectividad y sincronizar reportes pendientes. | RF-04, CU-02 |
| Listar los incidentes visibles según rol. | RF-05, CU-03 |
| Compartir un reporte por WhatsApp. | RF-06, CU-05 |
| Consultar contenido preventivo. | RF-07, CU-04 |
| Registrar gravedad y afectación a grupos vulnerables. | RF-08, CU-01 |
| Interfaz simple, solo Android, bajo consumo de datos, accesibilidad y tutorial de primer uso. | RNF-01 a RNF-05 |

---

## 2. Decisiones de diseño

### 2.1 Arquitectura por capas

El código se organiza en tres capas con dependencias en **un solo sentido** (presentación → dominio → datos), para separar interfaz, reglas y acceso a datos y facilitar el mantenimiento por futuros equipos:

| Capa | Contenido | Reglas |
|------|-----------|--------|
| **Presentación** (`ui`) | Pantallas (Activities/Fragments o Compose), adaptadores y el estado de cada pantalla (ViewModel). | No contiene reglas de negocio ni acceso directo a Room o a la red. |
| **Dominio** (`domain`) | Modelos (`Incidente`, `Usuario`, `CategoriaIncidente`, `ContenidoPreventivo`), enumeraciones (gravedad, estado) y casos de uso (registrar incidente, sincronizar, compartir). | Kotlin puro, sin dependencias de Android siempre que sea posible, para probarlo fácilmente. |
| **Datos** (`data`) | Repositorios, base local con Room, cliente de la API y módulo de sincronización. | Es la única capa que conoce Room y la red; expone modelos de dominio hacia arriba. |

Los métodos de dominio que el diagrama de clases de la ficha ubica en las clases (`Incidente.compartirWhatsapp()`, `ContenidoPreventivo.consultar()`) pasan a **casos de uso** o a clases de apoyo de la capa de dominio. El comportamiento descrito en CU-04 y CU-05 se mantiene; solo cambia dónde vive el código.

### 2.2 Offline first con Room

- **Todo reporte se guarda primero en Room**, aunque haya internet. La red nunca bloquea el registro (CU-01, RN-19, RN-20).
- Room es la capa de acceso sobre SQLite: `Entity` por tabla local, `Dao` con consultas y funciones `suspend`/`Flow`, y una clase `Database`.
- El estado de sincronización local usa `PENDIENTE_ENVIO`, `SINCRONIZADO` y `BORRADOR` para reportes que requieren corrección. El estado del incidente (`recibido`, `validado`, `rechazado` o `atendido`) lo define el servidor.
- Room conserva los datos mediante migraciones explícitas. La migración 6 → 7 agrega el UUID, la categoría, la referencia a la evidencia y el mensaje de error del envío.
- El acceso a Room y a la red es **asíncrono** (corrutinas), nunca en el hilo principal.

### 2.3 UUID generado en el dispositivo

La app crea y guarda un UUID al registrar el reporte (RN-22). Room conserva su identificador entero para la navegación local. WorkManager envía el UUID como `id_incidente` en cada intento.

### 2.4 Sincronización (CU-02, RN-21)

WorkManager reanuda la cola al recuperar la conectividad:

1. Al detectar conectividad, el módulo consulta los incidentes `pendiente` y los envía a la API **uno por uno**.
2. Un reporte pasa a `sincronizado` **solo tras recibir confirmación correcta** del servidor.
3. Ante un fallo de red o un error temporal, se reintenta después. Si la API rechaza un dato, el reporte vuelve a borrador con el mensaje de error y se puede corregir.
4. **No se borra ningún dato local** de un reporte pendiente antes de la confirmación.
5. Si el servidor responde que el UUID ya existía, se trata como éxito (reintento técnico) y se marca `sincronizado`.

Se pueden editar o eliminar borradores (RN-17, RN-18). Mientras un reporte está en la cola, la app conserva el contenido asociado a su UUID hasta obtener una respuesta.

### 2.5 GPS y cámara

- La ubicación se obtiene **solo al registrar un incidente**; no hay seguimiento permanente (5.6.7).
- Si el sistema no entrega la ubicación, la app pide activar el servicio o volver a intentar antes de registrar el reporte.
- Las fotos pendientes se guardan en el **espacio privado de la app**, no en directorios públicos (5.6.6). En Room se guarda la ruta del archivo, no la imagen.

### 2.6 Permisos

La app requiere Internet y solicita ubicación al registrar (5.6.8). La cámara del dispositivo captura la evidencia a través de un intent. Los cambios de estado aparecen dentro de la app cuando el servidor los habilita.

- Se piden **en el momento de uso**, con un mensaje sencillo que explica el motivo (por ejemplo, "necesitamos la ubicación para registrar dónde ocurrió el evento").
- Si se rechaza un permiso, la app indica qué funciones no estarán disponibles y permite seguir usando el resto.

### 2.7 Sesión y almacenamiento seguro

- Tras el registro inicial (nombre, teléfono, código de comuna) la **sesión persiste**: el usuario no se identifica en cada apertura (5.6.1).
- Solo debe volver a identificarse si cierra sesión, reinstala, cambia de dispositivo o se revoca su acceso.
- El token Bearer y el perfil se guardan en preferencias privadas de Android, separadas de Room. Comité y Administrador ingresan también su contraseña personal.
- La interfaz **solo muestra las funciones del rol**, pero la autorización real la aplica el backend.

### 2.8 Comunicación segura

- Toda comunicación con la API usa **HTTPS** (5.6.4). La app no se conecta a la base de datos ni contiene sus credenciales.
- La URL base de la API **no se escribe en el código**: se lee de configuración (ver [guía local](#5-guía-paso-a-paso-del-entorno-local)).
- Para desarrollo local se permite HTTP **solo en el build `debug`** y solo hacia el servidor local; el build `release` debe rechazar tráfico sin cifrar.
- Los errores se muestran con mensajes comprensibles, sin trazas, consultas ni direcciones internas (5.6.13). Ejemplo: *"No pudimos enviar el reporte. Se guardó en su dispositivo y se enviará cuando vuelva a tener conexión."*

### 2.9 WhatsApp

- Se comparte mediante el mecanismo de compartir del dispositivo (intent); **no hay integración de backend** y la app no pide ni guarda credenciales de WhatsApp (DD-06, 5.6.12).
- El usuario **confirma voluntariamente** antes de compartir.
- El menú de compartir usa el resumen comunitario con la categoría, el estado, la gravedad y la fecha (RN-27).

### 2.10 Accesibilidad y simplicidad (RNF-01, RNF-04, RNF-05)

El público incluye adultos mayores y personas con discapacidad:

- Botones grandes, texto legible y buen contraste.
- Opciones predeterminadas y el mínimo de texto escrito a mano (DD-03).
- Descripciones de contenido en elementos gráficos, para lectores de pantalla como TalkBack.
- Tutorial breve en el primer uso.

### 2.11 Bajo consumo de datos (RNF-03)

Se recomienda reducir el tamaño de las fotos antes de enviarlas y evitar peticiones innecesarias. El límite de tamaño lo valida además el backend.

---

## 3. Estructura del módulo

Estructura propuesta (el nombre de paquete es provisional; los archivos fuente son `.kt`):

```text
mobile-android/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/ec/edu/espol/cadeate/
│       │   │   ├── ui/              # Capa de presentación: pantallas y ViewModels
│       │   │   ├── domain/          # Capa de dominio
│       │   │   │   ├── model/       # Incidente, Usuario, CategoriaIncidente, ...
│       │   │   │   └── usecase/     # Registrar, sincronizar, compartir, ...
│       │   │   ├── data/            # Capa de datos
│       │   │   │   ├── local/       # Room: Database, Dao, Entity
│       │   │   │   ├── remote/      # Cliente HTTP y objetos de transferencia (JSON)
│       │   │   │   ├── repository/  # Implementaciones de repositorio
│       │   │   │   └── sync/        # Módulo de sincronización
│       │   │   └── util/            # Permisos, formato de mensajes, etc.
│       │   └── res/                 # Layouts, strings, imágenes
│       ├── debug/
│       │   └── res/xml/network_security_config.xml   # HTTP solo en debug
│       ├── test/                    # Pruebas unitarias
│       └── androidTest/             # Pruebas instrumentadas (incluye Room)
├── schemas/                         # Esquemas de Room exportados (se versionan)
├── local.properties                 # NO se versiona (URL de la API local)
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

## 4. Prerrequisitos

| Herramienta | Detalle |
|-------------|---------|
| **Git** | Para clonar y colaborar. |
| **Android Studio** | Versión estable reciente. Incluye el soporte de Kotlin, el JDK y el administrador del SDK de Android. |
| **JDK** | Gradle 9.5.0 usa JDK 21 para el daemon. El código conserva compatibilidad con Java 17. |
| **Android SDK** | Plataforma de compilación 37.1, `targetSdk` 36 y `minSdk` 27. |
| **Dispositivo o emulador Android** | Se recomienda un **teléfono físico** para probar GPS y cámara de forma realista. |
| **Backend en ejecución** | La identificación inicial y la descarga del catálogo requieren [`backend-api`](../backend-api/README.md). La app puede registrar reportes sin conexión después de obtener ambos. |

El catálogo de Gradle fija Kotlin 2.2.10 y Room 2.8.4. La app usa WorkManager 2.10.1 y OkHttp 4.12.0.

---

## 5. Guía paso a paso del entorno local

1. **Clona el repositorio**

   ```bash
   git clone <URL-del-repositorio>
   cd plataforma-cadeate
   git checkout main
   ```

2. **Abre el proyecto en Android Studio.** Elige *Open* y selecciona la carpeta `mobile-android/`, no la raíz del monorepo.

3. **Instala los componentes del SDK.** Si Android Studio lo pide, acepta instalar la plataforma y herramientas de compilación necesarias, y espera a que termine la sincronización de Gradle (*Gradle Sync*).

4. **Configura la URL de la API.** Crea o edita `local.properties` en `mobile-android/` (este archivo no se sube al repositorio):

   ```properties
   # Emulador: 10.0.2.2 apunta al localhost de tu computadora
   API_BASE_URL=http://10.0.2.2:8000/api/
   ```

   - **Emulador:** usa `10.0.2.2`.
   - **Teléfono físico por USB:** ejecuta `adb reverse tcp:8000 tcp:8000` y usa `http://127.0.0.1:8000/api/`. Para una conexión por red usa la URL HTTPS de la API.
   - El puerto `8000` es el predeterminado del servidor de desarrollo de Django.
   - El valor se expone al código mediante `BuildConfig`. Nunca lo escribas directamente en una clase.
   - En el CI este archivo no existe (no se versiona): el workflow lo genera con la variable de repositorio `API_BASE_URL` (ver [7.3](#73-api_base_url-en-el-ci)).

5. **Usa el build `debug` para probar por HTTP local.** `app/src/debug/res/xml/network_security_debug.xml` permite los hosts locales de desarrollo. Para producción configura la URL HTTPS.

6. **Levanta el backend** con MySQL siguiendo la guía de [`backend-api`](../backend-api/README.md).

7. **Ejecuta la app.** Selecciona un emulador o dispositivo y pulsa *Run*. En un teléfono físico activa antes las *Opciones de desarrollador* y la *Depuración USB*.

8. **Concede el permiso de ubicación** cuando registres un reporte.

9. **Crea tu rama de trabajo** antes de modificar código:

   ```bash
   git checkout -b feat/mobile/<descripcion-corta>
   ```

   Consulta la [convención de ramas y commits](../README.md#6-flujo-de-trabajo-github-flow-y-pull-requests).

> **Cuando cambies el esquema de Room:** sube la versión de la base y agrega la migración junto con el cambio.

---

## 6. Pruebas y verificación manual

Pruebas automáticas desde la terminal, dentro de `mobile-android/`:

```bash
./gradlew test                 # pruebas unitarias (dominio y casos de uso)
./gradlew lintDebug            # análisis estático de Android Lint
./gradlew connectedAndroidTest # pruebas instrumentadas, incluidas las de Room (requiere emulador o dispositivo)
```

En cada PR el CI ejecuta `testDebugUnitTest` y `lintDebug` (ver [sección 7](#7-integración-continua-y-publicación)). Las pruebas instrumentadas **no** corren en el CI porque necesitan un emulador: ejecútalas en local antes de abrir un PR que toque Room.

Lo que conviene cubrir con pruebas:

- **Dominio:** reglas de negocio de los casos de uso (por ejemplo, un reporte ya enviado no se puede editar ni eliminar).
- **Room:** los DAO se prueban con una base en memoria; las migraciones, con pruebas de migración que comprueben que los reportes `pendiente` se conservan.
- **Sincronización:** reintentos, respuesta de UUID existente y fallos de red.

### Prueba de integración con Android y MySQL

1. Levanta el backend con una base MySQL 8.4 de prueba. Ejecuta `python manage.py migrate` y `python manage.py createsuperuser`. Usa en esta última operación el mismo código de comuna que configuraste para `CODIGO_COMUNA`. Agrega `10.0.2.2` a `DJANGO_ALLOWED_HOSTS` si pruebas en emulador. Activa `INCIDENTE_NOTIFICACIONES=true` antes de levantar el servidor local para probar el historial de estados.
2. Abre Android con la URL local configurada. Registra una cuenta Ciudadano y otra para el Comité. Ingresa como Administrador, cambia el rol de la segunda cuenta a **Comité** y asígnale una contraseña personal. Desde el panel crea una categoría y una publicación preventiva. Comprueba que ambas aparecen para Ciudadano.
3. Con la sesión del Ciudadano abierta, entra en **Reportar** para descargar el catálogo. Configura una ubicación en los controles del emulador y toma una foto. Activa el modo avión y guarda el reporte. En **Mis reportes** debe verse **Pendiente de envío**. Recupera la conexión y comprueba que el mismo reporte pase a **Recibido por la parroquia**.
4. Ingresa como Comité. En **Por validar**, abre el reporte, verifica la evidencia y las coordenadas, ajusta la gravedad y cambia el estado a **Validado**. Debe salir de los pendientes y figurar en el listado comunitario.
5. Vuelve a ingresar como Ciudadano. Verifica que el estado refleje la validación y que aparezca **Cambios de estado**. Abre el reporte desde otra cuenta y comprueba que la vista comunitaria use el resumen. Pulsa **Compartir reporte** y elige WhatsApp en un dispositivo que lo tenga instalado.
6. En el backend, ejecuta `python manage.py test apps.test_integracion` para comprobar también la respuesta de un reintento con el mismo UUID, la visibilidad por rol y el acceso a la fotografía.

---

## 7. Integración continua y publicación

El workflow [`frontend-ci.yml`](../.github/workflows/frontend-ci.yml) se ejecuta en GitHub Actions. La vista general de los workflows y las reglas de versionado están en el [README raíz, sección 7](../README.md#7-integración-continua-cicd-y-versionado).

### 7.1 Qué ejecuta

| Job | Cuándo corre | Qué hace |
|-----|--------------|----------|
| `Android: Lint & Test` | Todo PR hacia `main`, push a `main` que toque `mobile-android/` y tags `android-v*` | Instala JDK 17, genera `local.properties`, ejecuta `testDebugUnitTest` y `lintDebug`. Sube el reporte de pruebas (7 días). |
| `Android: AAB sin firmar` | Push a `main` y tags (**no** en PR), si el job anterior pasó | Ejecuta `bundleRelease` y sube `app-release.aab` como artefacto (30 días), llamado `release-v<versionName>-build<versionCode>`. |
| `GitHub Release (Android)` | Solo tags `android-vX.Y.Z` | Crea el GitHub Release con notas automáticas, a partir de los PR fusionados desde el tag Android anterior. |

Los artefactos se descargan desde la pestaña *Actions* de GitHub, en la ejecución correspondiente, sección *Artifacts*.

### 7.2 Versión de la app

- **`versionName`:** el tag sin prefijo (`android-v1.2.0` produce `1.2.0`). Fuera de un tag es `1.0.0-dev.<n.º de ejecución>`.
- **`versionCode`:** el total de commits del historial. Siempre crece, y Google Play exige que cada AAB tenga un `versionCode` mayor que el anterior. Por eso no se reescribe el historial de `main`.
- El workflow las pasa a Gradle como `-PappVersionName` y `-PappVersionCode`. **`app/build.gradle.kts` debe leerlas**; si no, el AAB sale con la versión por defecto:

  ```kotlin
  android {
      defaultConfig {
          versionCode = (project.findProperty("appVersionCode") as String?)?.toIntOrNull() ?: 1
          versionName = (project.findProperty("appVersionName") as String?) ?: "1.0.0-local"
      }
  }
  ```

### 7.3 `API_BASE_URL` en el CI

`local.properties` no se versiona (sección 5), así que en el CI no existe. El workflow lo crea con la variable de repositorio `API_BASE_URL` (*Settings → Secrets and variables → Actions → Variables*).

- La URL debe ser **HTTPS**: el build `release` rechaza tráfico sin cifrar (sección 2.8).
- Es una variable y no un *secret* porque la URL de la API no es confidencial.
- Si la variable no existe, el workflow usa una URL de relleno (`https://api.invalid/api/`). El CI pasa, pero el AAB generado no sirve contra un servidor real.

### 7.4 Android Lint

`lintDebug` hace fallar el CI cuando encuentra errores. Si ya existen hallazgos que no se van a corregir de inmediato, se genera un `lint-baseline.xml` y se versiona, para que el CI falle solo ante problemas **nuevos**.

### 7.5 Lo que el CI no cubre todavía

- **Firma del AAB.** El archivo sale sin firmar y no se puede subir a Play Store. Cuando se defina la firma, el keystore y sus contraseñas van como *secrets* de GitHub, **nunca** en el repositorio. Perder el keystore impide actualizar la app publicada.
- **Pruebas instrumentadas** (`connectedAndroidTest`): necesitan emulador y no corren en el CI. Se ejecutan en local antes de abrir un PR que toque Room.
- **Publicación en Play Store.**
