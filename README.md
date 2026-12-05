# PeritaField (Android)

App Android *offline-first* para levantar y resguardar indicios en campo, con equipos por supervisor.
Kotlin · Jetpack Compose + Material 3 · MVVM + Clean Architecture · Hilt · Room · Retrofit 3 + kotlinx.serialization · DataStore · Navigation Compose · FCM · CameraX.
Backend: `peritafield-api`. `minSdk 26`, `compileSdk/targetSdk 35`, paquete `com.personal.peritafield`.

## Cómo ejecutarla
1. Abre el proyecto en Android Studio (JDK 17) y sincroniza Gradle.
2. API: debug apunta a `http://10.0.2.2:3000/api/` (API local desde el emulador); release a `https://peritafield.44-206-23-174.sslip.io/api/`. Se cambia en `app/build.gradle.kts` (`API_BASE_URL`).
3. Push: coloca tu `google-services.json` en `app/` (está en `.gitignore`; sin él la app compila pero no recibe push). La cuenta de servicio de Firebase Admin vive solo en el backend.
4. Pruebas: `./gradlew testDebugUnitTest`.

> Nota: este código se escribió sin toolchain Android disponible, por lo que **no se ha compilado**. Al primer sync pueden aparecer errores menores de imports o firmas; corrígelos antes de la entrega.

## Roles y equipos
- **Supervisor**: se registra *creando un equipo* (`teamName`). Genera códigos de invitación `PF-XXXX-XXXX` (rol dentro del código, vigencia 1/7/30 días, usos 1/5/10, revocables), ve y quita miembros.
- **Perito** y **Analista**: se registran con un código y quedan en el equipo con el rol del código. Nadie elige su propio rol. Un usuario = un equipo.
- Navegación por rol: perito → Expedientes (Room, funciona sin conexión) · supervisor/analista → Revisión (API). El supervisor además tiene barra inferior Expedientes · Equipo.
- Hay dos NavHost (sin sesión / con sesión): al cerrar sesión o recibir un 401 irrecuperable el grafo con sesión desaparece y "Atrás" no puede volver.

## Arquitectura
```
core/        di, network (AuthInterceptor, TokenAuthenticator, ApiCaller, ApiMessages, ConnectivityObserver),
             storage (SessionStorage sobre DataStore), database (Room), hardware (cámara, GPS, brújula, micrófono, dictado),
             permissions, navigation (Screen, AuthNavHost, AppNavHost, MainAppScreen)
features/    auth · team · contact · cases · evidences · sync · review · notifications
             cada una: data/{remote(api,models,mapper), local, repositories} · domain/{entities, repositories, usescases} · di · presentation/{screens, viewmodels}
ui/          theme y componentes reutilizables (estados vacío/error/carga, chips, formularios, diálogos)
```
- Los ViewModels solo consumen casos de uso; exponen `StateFlow<UiState>` inmutable y los Composables lo leen con `collectAsStateWithLifecycle`.
- Interfaces de repositorio en `domain`, implementaciones en `data`, todo provisto por módulos Hilt en `di/`.
- Los DTO `@Serializable` no salen de `data`; se mapean a entidades de dominio.
- Errores del servidor: el `code` de la API se traduce a español en `ApiMessages`.

## Cobertura de la rúbrica
| Requisito | Dónde |
| :-- | :-- |
| Login / Register / Contacto | `features/auth`, `features/contact` (formulario a la API + Intents de correo, teléfono, WhatsApp) |
| Token con interceptor, sesión persistente, 401 → Login | `core/network`, `core/storage/SessionStorage` |
| Room offline | casos y evidencias del perito, sincronización en `features/sync` |
| Hardware (≥3) | cámara, GPS, micrófono (+ brújula y dictado), detrás de interfaces de dominio |
| FCM | registro/baja del dispositivo con la sesión, canal propio, permiso `POST_NOTIFICATIONS` en contexto, tocar la notificación abre el expediente |
| Pruebas | `app/src/test`: casos de uso y ViewModels con fakes |
| Version Catalog | `gradle/libs.versions.toml` |

## Contrato de API que la app espera
Existentes: `auth/login`, `auth/register`, `auth/refresh`, `auth/logout`, `devices`, `cases`, `evidences`, `review/*`.

Nuevos (equipos y contacto):
| Método | Ruta | Descripción |
| :-- | :-- | :-- |
| POST | `auth/register` | Cuerpo con `teamName` (crea equipo, rol SUPERVISOR) **o** `inviteCode` (rol del código). Devuelve usuario con `teamName`. |
| GET | `invitations/{code}` | Vista previa pública: `teamName` y `role`. |
| GET | `teams/me` | Equipo, miembros e invitaciones. |
| DELETE | `teams/me/members/{id}` | Quita un miembro (solo supervisor). |
| POST | `teams/me/invitations` | Crea invitación (`role`, `validDays`, `maxUses`). |
| DELETE | `teams/me/invitations/{id}` | Revoca. |
| POST | `contact` | `message` (obligatorio, ≤2000), `subject` (opcional, ≤100). |

Códigos de error usados en la UI: `INVITE_INVALID`, `INVITE_EXPIRED`, `INVITE_REVOKED`, `INVITE_EXHAUSTED`, `EMAIL_IN_USE`, entre otros (ver `ApiMessages`).

Modelo de datos sugerido en el backend: tablas `teams` y `team_invitations`; `team_id` en `users` y en `cases`.

## Pendientes conocidos
- Aviso "Ya no perteneces al equipo" al iniciar sesión (solo está el mapeo del error).
- Fecha de última sincronización no mostrada.
- Documentos previos `LEEME_*.md` y `README_FLUJO_DE_INFORMACION.md` quedan como historial y pueden estar desactualizados.
