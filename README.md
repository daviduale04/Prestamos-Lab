# Sistema de Préstamo y Reserva de Equipos Tecnológicos — UPSE (Prestamos-Lab)

Aplicación web académica desarrollada para gestionar equipos de laboratorio universitario y solicitudes de préstamo desde la reserva hasta la devolución, aplicando **Arquitectura Hexagonal**, **Functional Core / Imperative Shell** y **Spring Security** con sesión server-side y protección **CSRF**.

## Integrantes del Equipo
* **David Guale:** Functional Core (domain), reglas deterministas puras, Docker/PostgreSQL, Spring Security (BCryptPasswordEncoder, sesión, CSRF SPA) y pruebas Niveles 1 y 5.
* **Derek Baque:** Puertos (ports), casos de uso (application), persistencia JPA con PostgreSQL (adapters/out/persistence) y pruebas Niveles 2 y 3.
* **Leonardo Valdivieso:** Adaptadores REST (adapters/in/web), manejo de errores HTTP, SPA en React + TypeScript con manejo de token CSRF sin localStorage y pruebas Niveles 4 y 6.

## Arquitectura (Hexagonal + Functional Core / Imperative Shell)
* **domain (Functional Core):** Java puro (records, sealed interfaces), sin Spring/JPA ni reloj del sistema. Implementa Equipo, Solicitud, Periodo, EstadoSolicitud, Perfil, Resultado<T, E>, ReglasPrestamo y ErrorDominio.
* **application:** Casos de uso (GestionCatalogoService, GestionSolicitudesService).
* **ports/out:** Puertos de salida (EquipoRepositoryPort, SolicitudRepositoryPort, RelojPort).
* **adapters (Imperative Shell):** Controladores REST (adapters/in/web), entidades y adaptadores JPA PostgreSQL (adapters/out/persistence) y SecurityConfig / ApplicationBeansConfig (adapters/config).

## Prerequisitos
* Java 21 (JDK 21)
* Docker Desktop (PostgreSQL 16 y Testcontainers)
* Node.js 20+ y npm

## Seguridad, Cuentas Sintéticas y CSRF
* **Autenticación:** Sesión server-side (JSESSIONID HttpOnly, SameSite=Lax) con contraseñas hasheadas en memoria mediante BCryptPasswordEncoder.
* **Aislamiento de Propiedad:** El servidor deriva el usuario desde Authentication, ignorando cualquier userId en el body. Anónimos reciben HTTP 401; accesos sin permiso o a solicitudes ajenas reciben HTTP 403.
* **CSRF:** CookieCsrfTokenRepository.withHttpOnlyFalse() + SpaCsrfTokenRequestHandler. React no usa localStorage; solicita GET /api/auth/csrf antes de mutaciones y renueva el token tras login/logout.

| Perfil | Usuario | Contraseña de demostración | Permisos |
| :--- | :--- | :--- | :--- |
| SOLICITANTE | solic1 | DemoSolic123! | Crear reservas; listar, consultar y cancelar solicitudes propias. |
| SOLICITANTE | solic2 | DemoSolic456! | Crear reservas; listar, consultar y cancelar solicitudes propias. |
| LABORATORISTA | lab1 | DemoLab123! | Administrar catálogo, filtrar todas las solicitudes, aprobar/rechazar, entregar y devolver. |

## Ejecución y Pruebas
1. Levantar PostgreSQL: `docker compose up -d`
2. Levantar Backend: `.\backend\mvnw.cmd -f backend/pom.xml spring-boot:run` (Salud: `GET http://localhost:8080/api/health`)
3. Levantar Frontend: `npm --prefix frontend install && npm --prefix frontend run dev` (Abrir `http://localhost:5173`)
4. Ejecutar pruebas (Niveles 1 a 6): `.\backend\mvnw.cmd -f backend/pom.xml test`

## Uso Responsable de IA (Vínculo con Unit 5)
* **Herramientas utilizadas:** Asistente de IA generativa (Gemini) para estructurar la separación hexagonal, tipos algebraicos (sealed interface Resultado y ErrorDominio), SpaCsrfTokenRequestHandler y casos borde de pruebas.
* **Relación con Unit 5:** Aplicación de Functional Core / Imperative Shell con funciones puras e inmutables en domain e inyección explícita del reloj (RelojPort) para determinismo en pruebas, aislando efectos secundarios (JPA/PostgreSQL, HTTP, sesión y CSRF) en los adaptadores.
* **Verificación humana:** Auditoría manual de ausencia de imports de Spring/JPA en domain, verificación de intervalos semiabiertos [inicio, fin) para periodos contiguos, inspección de localStorage vacío en navegador y validación de persistencia PostgreSQL mediante Testcontainers.
