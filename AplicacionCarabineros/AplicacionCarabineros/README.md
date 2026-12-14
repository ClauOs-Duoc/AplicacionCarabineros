# Aplicación Carabineros — Documentación técnica

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles · Evaluación Final Transversal

| Integrante | Aportes principales |
|---|---|
| **Roberto Castro** | Rúbricas y evaluación (nota 1,0–7,0), API Spring Boot + Neon + Render, sincronización sin conexión, clima con GPS, APK firmado |
| **Claudio Osorio** | App base: registro, inicio de sesión, alumnos, grupos y documentos; repositorio de la app; tablero Trello; pruebas en emulador |

| Repositorio / recurso | Enlace |
|---|---|
| App Android (este repositorio) | https://github.com/ClauOs-Duoc/AplicacionCarabineros |
| Microservicio Spring Boot | https://github.com/robertcast-hub/api-carabineros |
| API en producción | https://api-carabineros.onrender.com/api/salud |
| Planificación (Trello) | https://trello.com/b/N2oeqrks/aplicacioncarabineros |
| **APK firmado** | [`apk/app-release.apk`](apk/) |
| **Llave de firma (.jks)** | [`apk/carabineros-release.jks`](apk/) + `keystore.properties` (raíz) |

App Android para la **Escuela de Carabineros de Chile**: docentes e instructores gestionan alumnos, los agrupan,
cargan documentos (PDF/Word) y **evalúan con rúbricas** (nota 1,0–7,0). Además muestra el **clima** del lugar para
planificar la instrucción en terreno.

| | |
|---|---|
| **Lenguaje / UI** | Kotlin · Jetpack Compose · Material 3 |
| **Arquitectura** | MVVM por capas: Activity → ViewModel (StateFlow) → Repository → DAO (Room) / API (Retrofit) |
| **Almacenamiento local** | Room (SQLite) + SharedPreferences (sesión) + memoria interna (archivos) |
| **Microservicio propio** | API REST Spring Boot (Kotlin) en **Render**, base de datos PostgreSQL en **Neon** → repo `api-carabineros` |
| **API externa** | **Open-Meteo** (clima, sin API key) + GPS del teléfono |
| **Pruebas** | 86 pruebas unitarias JUnit en la app (+ 8 en la API) |
| **Distribución** | APK release firmado con llave propia (`.jks`) |
| minSdk / targetSdk | 33 / 37 |

## 1. Funcionalidades

| Módulo | Pantallas | Qué hace |
|---|---|---|
| Acceso | MainActivity, RegistroActivity, InicioSesionActivity, CerrarSesionActivity | Bienvenida animada, registro con **rol (Docente/Instructor)**, login, cierre de sesión |
| Inicio | PrincipalActivity | Saludo, **tarjeta de clima** (API externa), accesos rápidos con contadores |
| Usuario | PerfilActivity, EditarUsuarioActivity | Ver perfil (con rol), editar datos (pide contraseña actual) |
| Alumnos | ListaAlumnosActivity, AgregarAlumnoActivity, DetalleAlumnoActivity | Listar, agregar (validación de RUT), detalle; llamar y enviar correo (funciones nativas) |
| Grupos | ListaGruposActivity, AgregarGrupoActivity | Grupos de 3 alumnos, numeración que no se repite |
| Documentos | ListaDocumentosActivity, CargarDocumentoActivity, DetalleDocumentoActivity, VisorPdfActivity | Cargar PDF/Word (máx. 10 MB), ver, filtrar y eliminar |
| **Rúbricas** | ListaRubricasActivity, CrearRubricaActivity, DetalleRubricaActivity, EvaluarActivity | Crear rúbricas con criterios, evaluar a un alumno o a un grupo, ver resultados y promedio |

### Rúbricas (cómo funcionan)
- Una rúbrica tiene criterios con puntaje máximo (ej. "Presentación personal – 10 pts").
- Al evaluar se marca un nivel por criterio: **Logrado 100% · Medianamente logrado 60% · Por lograr 30% · No logrado 0%**.
- Nota chilena **1,0 a 7,0 con 60% de exigencia** (el 60% del puntaje = 4,0). La app la muestra en vivo y la **API calcula la nota oficial**.
- Evaluación grupal: cada integrante recibe su propia evaluación con la misma nota.
- Cada evaluación registra quién evaluó y su rol: "Evaluado por: Instructor Pérez".
- Las rúbricas son compartidas por todos los docentes/instructores, por eso se guardan solo en la API (no en Room).

## 2. Arquitectura

```mermaid
flowchart TB
    subgraph APP["App Android (Kotlin + Compose)"]
        UI["Activities + Composables<br/>(20 pantallas, Material 3)"]
        VM["ViewModels<br/>(StateFlow / UiState)"]
        REPO["Repositorios<br/>Usuario · Alumno · Grupo · Documento · Rubrica · Clima · Ubicacion"]
        ROOM[("Room / SQLite<br/>4 tablas")]
        PREFS[("SharedPreferences<br/>sesión")]
        FILES[("Memoria interna<br/>PDF y Word")]
        API_CLIENT["ApiClient (Retrofit)"]
        CLIMA_CLIENT["ClimaClient (Retrofit)"]
        GPS["GPS (LocationManager)"]
        UI --> VM --> REPO
        REPO --> ROOM
        REPO --> FILES
        REPO --> API_CLIENT
        REPO --> CLIMA_CLIENT
        REPO --> GPS
        UI --> PREFS
    end
    subgraph NUBE["Nube"]
        RENDER["API Spring Boot<br/>(Render, Docker)"]
        NEON[("PostgreSQL<br/>Neon")]
        METEO["Open-Meteo<br/>(API externa)"]
    end
    API_CLIENT -- "HTTPS JSON" --> RENDER --> NEON
    CLIMA_CLIENT -- "HTTPS JSON" --> METEO
```

**Flujo MVVM (ejemplo: evaluar):**
1. El usuario marca niveles y presiona *Guardar evaluación* → `EvaluarActivity` llama a `viewModel.guardar()`.
2. `EvaluarViewModel` valida (alumno/grupo elegido, todos los criterios con nivel) y llama a `RubricaRepository.evaluar()`.
3. El repositorio envía `POST /api/evaluaciones` con Retrofit; la API calcula la nota y la guarda en Neon.
4. El ViewModel actualiza `uiState` → `collectAsStateWithLifecycle()` detecta el cambio → Compose muestra el resultado.

**Funciona sin señal y sincroniza después (offline-first):**
- **Sin señal:** usuarios, alumnos, grupos y documentos se guardan en Room con un id local (`IdsLocales`).
  Las rúbricas se ven desde la última copia guardada (`AlmacenRubricas`) y **evaluar** funciona: la evaluación queda en una **cola**.
- **Al volver la señal** (o al abrir Inicio, o con el botón *Sincronizar*), `SincronizacionRepository` sube todo en orden:
  **usuario → alumnos → grupos → documentos → evaluaciones**, reemplaza cada id local por el id de Neon
  (`SincronizacionDAO`, con `@Transaction`) y luego descarga lo último del servidor.
- Inicio muestra "N cambios guardados en el teléfono" o "Todo sincronizado con la nube".
- Si la señal se corta a mitad de camino, lo que falta queda pendiente para la próxima vez (no se pierde nada).
- Solo **crear una rúbrica nueva** y el **clima** necesitan conexión.

## 3. Estructura del código

```
app/src/main/java/com/example/aplicacioncarabineros/
├── *Activity.kt        20 pantallas (cada una con su @Composable)
├── viewmodel/          ViewModels + UiState de cada pantalla
├── data/               Repositorios, DAOs de Room, AppDatabase, SesionManager, IdsLocales,
│                       SincronizacionRepository + SincronizacionDAO, AlmacenRubricas (copia y cola sin señal)
│   └── remote/         ApiService + ApiClient (Spring Boot), ClimaApi + ClimaClient (Open-Meteo), ErroresRed
├── model/              Entidades Room (Usuario, Alumno, Grupo, Documento) y modelos de API (Rubrica, Clima)
├── util/               Validaciones (RUT, correo...), Calificaciones (nota 1-7), CodigoClima, Seguridad (SHA-256)
└── ui/componentes/     Barras, CampoTexto, Selector, Tarjetas, TarjetaClima, TarjetasRubrica, Navegacion
```

## 4. Integración con el microservicio (Spring Boot)

URL configurable en `gradle.properties` → `BuildConfig.API_URL` (sin tocar código):
```
API_URL=https://api-carabineros.onrender.com/     # nube (emulador y celular)
# API_URL=http://10.0.2.2:8080/                    # API local, solo emulador
```

| Recurso | Endpoints que usa la app |
|---|---|
| Usuarios | `POST /api/usuarios`, `POST /api/usuarios/login`, `PUT /api/usuarios/{id}` |
| Alumnos | `GET/POST /api/alumnos` |
| Grupos | `GET/POST /api/grupos` |
| Documentos | `POST /api/documentos` (multipart), `DELETE /api/documentos/{id}` |
| Rúbricas | `GET/POST /api/rubricas`, `GET/DELETE /api/rubricas/{id}` |
| Evaluaciones | `POST /api/evaluaciones`, `GET /api/evaluaciones/rubrica/{id}` |

## 5. API externa: Open-Meteo
- `GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=..&daily=..` (sin API key).
- Cliente Retrofit **separado** (`ClimaClient`) para no interferir con el microservicio propio.
- Ubicación: GPS (`ACCESS_COARSE_LOCATION`); sin permiso o sin señal usa la Escuela de Carabineros (Santiago).
- Muestra temperatura, sensación, humedad, viento, pronóstico de 3 días y una recomendación para instrucción en terreno.

## 6. Pruebas unitarias (86)

| Archivo | Pruebas | Qué valida |
|---|---|---|
| `ValidacionesTest` | 13 | RUT (dígito verificador), correo, contraseña, teléfono, nombre |
| `UsuarioRepositoryTest` | 16 | Registro/login con y sin conexión, hash de contraseña, correo repetido (409) |
| `AlumnoRepositoryTest` | 5 | Agregar con/sin conexión, RUT repetido |
| `ErroresRedTest` | 4 | Clasificación de errores de red (IOException, 5xx, 409) |
| `IdsLocalesTest` | 2 | Ids locales vs ids del servidor |
| `ClimaRepositoryTest` | 8 | Conversión de la respuesta de Open-Meteo, datos faltantes, sin internet |
| `CodigoClimaTest` | 8 | Códigos WMO → texto, emoji y recomendación |
| `CalificacionesTest` | 19 | Nota 1–7 al 60%, niveles de logro, validaciones del formulario de rúbricas |
| `RubricaRepositoryTest` | 11 | Crear rúbrica, evaluar alumno y grupo, 409 al eliminar, **copia sin señal, cola de evaluaciones y envío al volver la señal** |

Se usan **dobles de prueba** (`FakeApiService`, `FakeUsuarioDao`, `FakeAlumnoDao`, `FakeClimaApi`) para que las
pruebas no dependan de internet ni de un dispositivo. Ejecutar: clic derecho en `app/src/test` → *Run 'Tests in…'*,
o `.\gradlew testDebugUnitTest`.

## 7. APK firmado
- **APK:** `apk/app-release.apk` (modo release, firmado).
- **Llave:** `apk/carabineros-release.jks` (RSA 2048, validez 25 años, alias `carabineros`).
- **Configuración:** `keystore.properties` (raíz) → `app/build.gradle.kts` lo lee en `signingConfigs.release` y lo aplica en `buildTypes.release`.
- **Generar:** `.\gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (se copia a `apk/`).
- **Verificar:** `apksigner verify --verbose --print-certs apk/app-release.apk` → "Verified using v2 scheme".
- Paso a paso: [`GUIA_APK_FIRMADO.md`](GUIA_APK_FIRMADO.md).

> La llave y sus contraseñas se incluyen en el repositorio porque la pauta del EFT lo solicita
> ("firmarlo con un .jks y dejarlo funcional en el repositorio junto a su configuración").
> Es una llave académica: en un proyecto real se guardaría fuera del repositorio.

## 8. Seguridad
- Contraseñas guardadas como hash SHA-256 (nunca en texto plano).
- Credenciales de la base de datos solo en variables de entorno de Render (no en el código).
- Permiso de ubicación (`ACCESS_COARSE_LOCATION`) pedido en tiempo de ejecución; sin permiso se usa una ubicación por defecto.
- Mejoras planificadas: autenticación por token (JWT) en la API y hash con sal (BCrypt) en el servidor.

## Cobertura de pruebas
- Las 86 pruebas cubren la lógica de repositorios (Usuario, Alumno, Rúbrica, Clima), validaciones,
  cálculo de notas, errores de red e ids locales, con dobles de prueba (Fakes), sin internet ni emulador.
- Cobertura medida con JaCoCo (incluido en Android Gradle Plugin, `enableUnitTestCoverage = true` en `debug`):
  `.\gradlew createDebugUnitTestCoverageReport` → `app/build/reports/coverage/test/debug/index.html`.
- Pendiente: pruebas de los ViewModels.

## 9. Planificación y trabajo colaborativo
- Tablero Trello: https://trello.com/b/N2oeqrks/aplicacioncarabineros (tarjetas asignadas por integrante, con etiquetas y checklist).
- Commits por persona: pestaña **Insights → Contributors** de cada repositorio, o `git shortlog -sn`.
- App: commits de Claudio Osorio y Roberto Castro · API: commits de Roberto Castro.
