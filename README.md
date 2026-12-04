# Junta Zaror · Gestión de Arriendos Junta de Vecinos Población Zaror

**Equipo 7 · DSY1105 Desarrollo de Aplicaciones Móviles · Duoc UC**

**Integrantes:**
- Pablo Esteban Soto Aranda
- Maximiliano Andrés Mondaca Grandon

---

## 1. Descripción del proyecto

Aplicación Android para la **Junta de Vecinos Población Zaror** (Los Jazmines 425, Cerrillos).
Resuelve el problema del caso: el control de reservas de las dependencias comunitarias es manual
(riesgo de reservas duplicadas) y la información financiera está dispersa, lo que reduce la
transparencia hacia los vecinos.

La app permite:
- **Solicitar y gestionar arriendos** de las dependencias (salón, sala de reuniones, multicancha) **sin duplicidad** de horarios.
- **Consultar el pronóstico del tiempo** de Cerrillos (API externa Open-Meteo) al elegir la fecha del arriendo: si se pronostica lluvia y se eligió la multicancha (al aire libre), la app recomienda el salón techado.
- **Registrar ingresos y gastos** con **foto del comprobante** (cámara o galería).
- **Transparentar** el saldo, los ingresos y los gastos a todos los vecinos.
- **Administrar usuarios y roles** (rol Administrador).
- **Iniciar sesión, registrarse, recuperar la contraseña y editar el perfil.**
- **Notificar** la confirmación de reservas y el registro de pagos.

## 2. Roles de usuario (4 roles con privilegios distintos)

| Rol | Solicitar arriendo | Confirmar / rechazar arriendos | Registrar ingresos y gastos | Gestionar usuarios y roles | Ve las reservas |
|---|:-:|:-:|:-:|:-:|---|
| **Vecino/a** | ✔ | – | – | – | Solo las suyas |
| **Directiva / Secretaría** | ✔ | ✔ | ✔ | – | Todas |
| **Tesorería** | ✔ | – | ✔ | – | Todas |
| **Administrador/a** | ✔ | – | – | ✔ | Todas |

Los privilegios están en el `enum class Rol` de la app (`data/model/Usuario.kt`). El servidor también los controla: `ms-admin` lee el rol dentro del token JWT y responde **403** si alguien sin rol de administrador intenta listar usuarios o cambiar roles.

**Reglas de negocio:**
1. **No se permiten reservas duplicadas**: una dependencia no puede tener dos reservas activas en la misma fecha y bloque. El servidor (`ms-reservas`) valida la disponibilidad y responde `409 Conflict` si el bloque está tomado.
2. Las reservas se piden desde hoy y con **máximo 90 días** de anticipación. Los asistentes no pueden superar la capacidad.
3. Todo **gasto** requiere **foto del comprobante**. Los movimientos no se pueden eliminar (trazabilidad) ni tener fecha futura.
4. No puede haber dos cuentas con el mismo correo. El RUT se valida con su dígito verificador.
5. Para **recuperar la contraseña** se debe ingresar el correo **y** el RUT registrados; si no coinciden, el servidor responde 400 sin decir cuál está mal.
6. Un administrador no puede cambiarse su propio rol.

## 3. Funcionalidades implementadas

| Requisito de la pauta | Implementación |
|---|---|
| Pantallas y navegación | Material Design 3, `NavHost` + `NavController`, rutas con `sealed class Screen`, barra inferior (`NavigationBar`) y `NavigationRail` en pantallas anchas. Pantallas: Splash, Login, Registro, **Recuperar contraseña**, Inicio, Reservas, Nueva reserva, Dependencias, Finanzas, Nuevo movimiento, Detalle de movimiento, Perfil y **Gestión de usuarios**. |
| Formularios validados con íconos y mensajes | 7 formularios: **Login, Registro, Recuperar contraseña, Solicitud de arriendo, Registro de movimiento, Edición de perfil y Cambio de rol**. Cada campo tiene ícono, borde rojo (`isError`), ícono de error y mensaje (`supportingText`). |
| Validaciones desde la lógica | `utils/Validaciones.kt` (funciones puras, sin Compose) usadas por los ViewModels. |
| Gestión de estado desacoplada | Cada ViewModel expone `StateFlow`; la UI lo lee con `collectAsState()`. La navegación se hace con eventos (`MainViewModel` + `NavigationEvent`). |
| Animaciones funcionales | Transiciones entre pantallas, splash animado, botón con estado de carga (`AnimatedContent`), mensajes de éxito/error (`AnimatedVisibility`), color de estado (`animateColorAsState`), saldo tipo contador (`animateFloatAsState`), listas animadas (`animateItem`), tarjeta del clima con transición entre cargando/error/datos. |
| Persistencia **local** | **Room (SQLite)**: copia local de usuarios, reservas y movimientos (se ven sin conexión). **DataStore Preferences**: sesión (id + token JWT) y preferencia de notificaciones. |
| Persistencia **externa** | **MySQL**, una base de datos por microservicio (`bd_junta_admin`, `bd_junta_reservas`, `bd_junta_finanzas`). Es la fuente oficial de los datos. |
| Recursos nativos (mín. 2) | **Cámara** (`TakePicture` + `FileProvider` + permiso `CAMERA` en tiempo de ejecución), **Galería** (`GetContent`) y **Notificaciones locales** (`POST_NOTIFICATIONS` en Android 13+). |
| Backend propio (microservicios) | `api-gateway`, `ms-admin`, `ms-reservas` y `ms-finanzas` en Spring Boot con JWT. CRUD desde la app (GET, POST, PUT, DELETE). |
| **API externa pública** | **Open-Meteo** (clima), consumida con **Retrofit** desde `data/remote/clima/`. Se muestra en Inicio (clima actual y 7 días) y en el formulario de reserva (pronóstico del día elegido y recomendación). No pasa por nuestro gateway ni se guarda en Room. |
| POO: herencia y polimorfismo | `CondicionClima` (clase base) → `ClimaFavorable` / `ClimaAdverso` → `Despejado`, `Lluvia`, `Tormenta`…: cada una sobrescribe `recomendacion()`. También `sealed class Screen`, `NavigationEvent`, `ClimaUiState` y las excepciones del backend. |
| Manejo de excepciones | `try-catch` por tipo (`IOException`, `HttpException`, `JsonParseException`) en `ClimaViewModel`; `ErroresApi` traduce los errores a mensajes claros; el backend usa `@RestControllerAdvice` con 400, 403, 404 y 409. |
| Pruebas unitarias | **Kotest + MockK + JUnit 5** en `app/src/test` (sección 10). |
| APK firmado | `app/keystore/juntazaror-release.jks` + configuración `signingConfigs` en `app/build.gradle.kts` (sección 11). |
| Adaptabilidad | `WindowSizeClass`: Inicio compacto/expandido, `NavigationRail`, formularios con ancho máximo. |

## 4. API externa: Open-Meteo

| | |
|---|---|
| Servicio | [Open-Meteo Forecast API](https://open-meteo.com/en/docs) — pública, gratuita y sin API key |
| URL base | `https://api.open-meteo.com/` |
| Endpoint | `GET /v1/forecast?latitude=-33.49&longitude=-70.71&current=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=America/Santiago&forecast_days=16` |
| Código | `ClimaApiService` (interfaz Retrofit) → `ClimaRetrofitInstance` (instancia propia) → `ClimaRepository` → `ClimaViewModel` → `TarjetaClima` y `TarjetaPronosticoReserva` |

**Diferencia con los microservicios propios:** tiene su propia instancia de Retrofit con otra URL base (HTTPS en Internet), no usa token JWT ni pasa por el gateway, y sus datos no se guardan en Room ni en MySQL. Si Open-Meteo falla, solo la tarjeta del clima muestra un error con botón "Reintentar": reservas, finanzas y usuarios siguen funcionando.

## 5. Arquitectura y estructura de carpetas

Patrón **MVVM**: la UI (Composables) solo muestra el estado y avisa eventos; el **ViewModel** contiene la
lógica de presentación y expone `StateFlow` (la UI lo lee con `collectAsState`); el **Repository** es la única puerta a los datos: pide la información al **backend con Retrofit** y guarda una copia en **Room** para mostrarla sin conexión.
Cada ViewModel extiende `AndroidViewModel` y carga sus datos con `cargarDatos()` dentro de `viewModelScope.launch`, como en la Guía 12.

```
app/src/main/java/cl/duoc/juntazaror/
├── MainActivity.kt            → Punto de entrada: crea el canal de notificaciones y llama a AppNavigation
├── data/
│   ├── model/                 → Entidades Room (Usuario, Reserva, Movimiento) y estados de formularios
│   ├── local/                 → AppDatabase (Room, copia local), DAOs, Converters, SesionDataStore (sesión + token)
│   ├── remote/                → ApiService (Retrofit), RetrofitInstance, ErroresApi, dto/ (JSON de la API + Mapeos)
│   │   └── clima/             → API EXTERNA Open-Meteo: ClimaApiService, ClimaRetrofitInstance, PronosticoDto
│   └── repository/            → UsuarioRepository, ReservaRepository, MovimientoRepository,
│                                DependenciaRepository, SesionRepository, ClimaRepository
├── viewmodel/                 → MainViewModel (navegación), AuthViewModel, ReservaViewModel,
│                                FinanzasViewModel, PerfilViewModel, DependenciaViewModel,
│                                ClimaViewModel (API externa), GestionUsuariosViewModel (administrador)
├── navigation/                → Screen (rutas), NavigationEvent, AppNavigation (NavHost)
├── ui/
│   ├── screens/               → Pantallas (login, registro, recuperar clave, inicio/, reservas/,
│   │                            finanzas/, perfil, gestión de usuarios)
│   ├── components/            → Componentes reutilizables (CampoTextoValidado, SelectorDesplegable,
│   │                            CampoFecha, BotonCarga, ImagenInteligente, BotonesImagen, tarjetas…)
│   ├── theme/                 → Colores, tipografía y tema Material 3
│   └── utils/                 → WindowSizeUtils (adaptabilidad)
└── utils/                     → Validaciones, Formatos, ImagenUtils, NotificacionHelper

app/src/test/        → Pruebas unitarias (Kotest + MockK)
app/src/androidTest/ → Pruebas de interfaz (Compose + JUnit)

backend/             → Microservicios Spring Boot (ver sección 8)
├── api-gateway/     → Puerto 9090. Único punto de entrada de la app. Valida el token JWT.
├── ms-admin/        → Puerto 9091. Usuarios, roles, login y registro (genera el JWT).
├── ms-reservas/     → Puerto 9092. Reservas y disponibilidad de dependencias.
├── ms-finanzas/     → Puerto 9093. Ingresos, gastos y resumen financiero.
└── docker-compose.yml
```

## 6. Tecnologías

**App:** Kotlin 2.0 · Jetpack Compose · Material Design 3 · Navigation Compose · ViewModel + StateFlow ·
Room (SQLite) + KSP · DataStore Preferences · Retrofit 2 + Gson · Coil · Activity Result API · FileProvider ·
Kotest · MockK · JUnit 5 · Compose UI Test.

**Backend:** Java 21 · Spring Boot · Spring Cloud Gateway · Spring Security (JWT) · Spring Data JPA ·
MySQL · Lombok · Docker Compose · JUnit 5 + Mockito + MockMvc.

**Herramientas colaborativas:** GitHub (repositorio y commits de cada integrante) y Trello (planificación de tareas).

## 7. Pasos para ejecutar

> Primero se levanta el **backend** (sección 8) y luego la app.

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Pablo-Soto-Guajardo/JuntaVecinos.git
   ```
2. Abrir la carpeta en **Android Studio** y esperar la sincronización de Gradle. El **Gradle JDK** debe ser **21** (File → Settings → Build Tools → Gradle).
3. Elegir un emulador (**Device Manager**) o conectar un teléfono con **Depuración USB**.
4. La app usa `BASE_URL = "http://127.0.0.1:9090/"` (`data/remote/RetrofitInstance.kt`). Con el emulador o el celular ya encendido, ejecutar:
   ```bat
   adb reverse tcp:9090 tcp:9090
   ```
   (`adb` está en `%LOCALAPPDATA%\Android\Sdk\platform-tools`). Repetirlo cada vez que se reinicie el emulador.
5. Presionar **Run ▶ 'app'**. La API del clima necesita que el emulador tenga Internet.
6. Ingresar con una cuenta de prueba (las crea `ms-admin` al iniciar; contraseña de todas: **`junta123`**):

| Rol | Correo |
|---|---|
| Vecino/a | `vecino@zaror.cl` |
| Directiva | `directiva@zaror.cl` |
| Tesorería | `tesoreria@zaror.cl` |
| Administrador/a | `admin@zaror.cl` |

También se puede crear una cuenta de vecino/a desde **"Regístrate"** y cambiar la contraseña desde **"¿Olvidaste tu contraseña?"** (correo + RUT).

### Permisos que solicita la app
- **Cámara**: al tocar "Cámara" por primera vez (foto de perfil o comprobante).
- **Notificaciones** (Android 13+): al ingresar por primera vez o al activarlas en Perfil.
- **Internet**: backend propio y API del clima.
- La **galería** usa el selector del sistema y no necesita permiso en tiempo de ejecución.

## 8. Backend (microservicios)

Requisitos: **Docker Desktop** y **MySQL** encendido en el puerto 3306 con usuario `root` sin contraseña (XAMPP o Laragon).
Cada microservicio crea su propia base de datos (`bd_junta_admin`, `bd_junta_reservas`, `bd_junta_finanzas`).

```bat
cd backend
actualizar-maven.bat          :: solo la primera vez (Maven desde el mirror de Google)
build-all.bat                 :: compila los 4 proyectos y genera los .jar
docker compose up -d --build  :: levanta los 4 contenedores
```

Para detenerlos: `docker compose down`.

**Sin Docker** (por ejemplo si el PC no permite instalar WSL): con MySQL encendido, ejecutar `build-all.bat` y luego `iniciar-sin-docker.bat`. Se abren 4 ventanas, una por servicio; no se deben cerrar.

### Endpoints propios (todos a través del gateway `http://localhost:9090`)

| Microservicio | Método | Ruta | Token | Descripción |
|---|---|---|---|---|
| ms-admin | POST | `/auth/login` | No | `{correo, clave}` → `{status, token, usuario}` |
| ms-admin | POST | `/auth/register` | No | Crea un vecino y devuelve su token (409 si el correo existe) |
| ms-admin | POST | `/auth/recuperar` | No | `{correo, rut, nuevaClave}` → cambia la contraseña (400 si correo y RUT no coinciden) |
| ms-admin | GET | `/usuarios` | Sí (Administrador) | Lista de usuarios (403 para otros roles) |
| ms-admin | GET | `/usuarios/{id}` | Sí | Datos de un usuario |
| ms-admin | PUT | `/usuarios/{id}` | Sí | Edita nombre, teléfono y dirección (perfil) |
| ms-admin | PUT | `/usuarios/{id}/rol` | Sí (Administrador) | `{rol}` → cambia el rol (403 para otros roles) |
| ms-admin | GET | `/usuarios/{id}/exists` | Sí | Lo usa ms-reservas para validar al solicitante |
| ms-reservas | GET | `/reservas/dependencias` | No | Catálogo de dependencias (capacidad y tarifa) |
| ms-reservas | GET | `/reservas` | Sí | Lista de reservas |
| ms-reservas | POST | `/reservas` | Sí | Solicita una reserva (409 si el bloque está ocupado) |
| ms-reservas | PUT | `/reservas/{id}/estado` | Sí | `{estado: CONFIRMADA o RECHAZADA}` |
| ms-reservas | DELETE | `/reservas/{id}` | Sí | Cancela una solicitud pendiente |
| ms-finanzas | GET | `/movimientos` | Sí | Lista de ingresos y gastos |
| ms-finanzas | GET | `/movimientos/resumen` | Sí | Total de ingresos, gastos y saldo |
| ms-finanzas | POST | `/movimientos` | Sí | Registra un ingreso o gasto (los gastos exigen comprobante) |

Las rutas con token necesitan el encabezado `Authorization: Bearer <token>`.

### Endpoint externo

| Servicio | Método | Ruta | Token | Descripción |
|---|---|---|---|---|
| Open-Meteo | GET | `https://api.open-meteo.com/v1/forecast` | No | Clima actual y pronóstico de 16 días de Cerrillos |

## 9. Almacenamiento local vs externo

| | Local (en el teléfono) | Externo (microservicios) |
|---|---|---|
| Tecnología | Room (SQLite) + DataStore | MySQL (una base por microservicio) |
| Qué guarda | Copia de usuarios, reservas y movimientos; sesión (id + token); preferencia de notificaciones; foto de perfil | Usuarios con su contraseña encriptada, reservas, movimientos |
| Para qué | Abrir la app al instante y ver datos sin conexión | Fuente oficial compartida por todos los vecinos; decide la disponibilidad de los bloques |
| Clima (API externa) | No se guarda | No se guarda: se consulta cada vez a Open-Meteo |

## 10. Pruebas

| Dónde | Cómo se ejecutan | Qué prueban |
|---|---|---|
| `app/src/test` | Clic derecho en la carpeta `test` → **Run 'Tests in…'**. Para ver el porcentaje: **Run 'Tests in…' with Coverage** | ViewModels (`ClimaViewModel`, `DependenciaViewModel`, `MainViewModel`), repositorios con API simulada (MockK), API externa, roles, polimorfismo del clima, validaciones, formatos, mapeos y mensajes de error |
| `app/src/androidTest` | Con emulador encendido: clic derecho en `androidTest` → **Run** | Pantalla de dependencias y formulario de login (Compose UI Test) |
| `backend/*/src/test` | `backend\test-all.bat` | Servicios (Mockito) y controladores (MockMvc), incluida la recuperación de contraseña y los permisos del administrador |

## 11. APK firmado

| Archivo | Ubicación |
|---|---|
| Llave de firma (.jks) | `app/keystore/juntazaror-release.jks` (alias `juntazaror`) |
| Datos de la firma | `keystore.properties` (raíz del proyecto) |
| Configuración | `signingConfigs { create("release") { … } }` y `signingConfig` del `release` en `app/build.gradle.kts` |
| APK firmado | `apk/JuntaZaror-v2.0-release.apk` |

Cómo se genera:
1. **Build → Generate Signed App Bundle or APK… → APK → Next**.
2. Elegir `app/keystore/juntazaror-release.jks`, alias `juntazaror` y las contraseñas de `keystore.properties`.
3. Variante **release** → **Create**. Android Studio deja el archivo en `app/release/app-release.apk`.
4. Copiarlo a la carpeta `apk/` con el nombre `JuntaZaror-v2.0-release.apk`.

También se puede generar con `gradlew assembleRelease`, porque `build.gradle.kts` ya tiene la firma configurada.

> En un proyecto real la llave y sus contraseñas no se suben a un repositorio público. Aquí se incluyen porque la pauta pide dejar la firma funcional en el repositorio.

## 12. Trabajo colaborativo

- **GitHub:** cada integrante sube sus commits desde su propia cuenta. El historial (`git log`) y la pestaña *Insights → Contributors* muestran los aportes de cada uno.
- **Trello:** tablero con las tareas del proyecto (Por hacer / En progreso / Hecho), cada tarjeta asignada a su responsable y con el enlace al commit que la resolvió: https://trello.com/b/JevMd1Jg/juntavecinos-grupo-7

| Etapa | Pablo Soto | Maximiliano Mondaca |
|---|---|---|
| Evaluaciones parciales (commits 1 a 10) | Configuración Gradle, capa remota (Retrofit), repositorios, tema y componentes, api-gateway y ms-admin con JWT, pruebas unitarias | Modelos, Room y DataStore, utilidades y validaciones, ViewModels y navegación, pantallas, ms-reservas y ms-finanzas, pruebas de interfaz, README |
| Entrega final EFT (6 commits) | API externa Open-Meteo, rol Administrador y 4 roles, recuperación de contraseña y permisos en ms-admin, pantallas de recuperación y gestión de usuarios, nuevas pruebas unitarias, firma del APK y README final | – |

### Commits de la entrega final (subidos por Pablo Soto)

| # | Commit |
|---|---|
| 1 | API externa Open-Meteo: Retrofit, repositorio, ViewModel y tarjetas del clima |
| 2 | Rol Administrador: 4 roles con privilegios diferenciados en la app |
| 3 | ms-admin: recuperacion de contrasena, permisos de administrador y pruebas |
| 4 | Pantallas de recuperar contrasena y gestion de usuarios |
| 5 | Pruebas unitarias de la EFT y firma del APK con .jks |
| 6 | README de la entrega final: API externa, endpoints, roles y APK firmado |
| 7 | APK firmado v2.0 y README con el tablero de Trello |
