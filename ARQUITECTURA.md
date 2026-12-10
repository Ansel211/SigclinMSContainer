# Arquitectura de SIGCLIN en microservicios

Material del **punto 1 de la exposición** (diagrama de arquitectura) y guion de las diapositivas.

- Diagrama editable: [ARQUITECTURA_DIAGRAMA.drawio](ARQUITECTURA_DIAGRAMA.drawio). Ábrelo en <https://app.diagrams.net> (Archivo → Abrir desde → Dispositivo) o en draw.io Desktop. Para la PPT, expórtalo como PNG con zoom al 200 % o como SVG.
- Abajo está el mismo diagrama en Mermaid. GitHub lo muestra directamente; en VS Code hace falta una extensión de vista previa de Mermaid.
- Comandos de despliegue y credenciales de desarrollo: [DEPLOY_GUIA.md](DEPLOY_GUIA.md).

## Diagrama (Mermaid)

```mermaid
flowchart TB
    cliente["Cliente<br/>Frontend Angular<br/>localhost:4200"]

    subgraph infra["Infraestructura"]
        configsrv["CONFIG SERVER (8888)<br/>Configuración centralizada"]
        eurekasrv["EUREKA SERVER (8761)<br/>Service Discovery"]
    end

    subgraph eco["Ecosistema Microservicios"]
        gateway["API GATEWAY (8080)<br/>CORS + JwtAuthenticationFilter"]
        auth["AUTH SERVICE (8084)"]
        medicos["MEDICOS SERVICE (8083)"]
        citas["CITAS SERVICE (8081)"]
        pacientes["PACIENTES SERVICE (8082)"]
        clinica["CLINICA SERVICE (8085)"]
        authdb[("auth_db (5433)<br/>PostgreSQL 16")]
        medicosdb[("medicos_db (5434)<br/>PostgreSQL 16")]
        citasdb[("citas_db (5436)<br/>PostgreSQL 16")]
        pacientesdb[("pacientes_db (5435)<br/>PostgreSQL 16")]
        clinicadb[("clinica_db (5437)<br/>PostgreSQL 16")]
    end

    %% Acceso del cliente: solo por el gateway
    cliente ==>|"HTTP + JWT (Bearer)"| gateway
    cliente -.-x|"directo: 403"| auth
    cliente -.-x|"directo: 403"| clinica

    %% Rutas del gateway (lb:// = Eureka + balanceo)
    gateway -->|"/auth/**"| auth
    gateway -->|"/medico/**"| medicos
    gateway -->|"/cita/**"| citas
    gateway -->|"/paciente/**"| pacientes
    gateway -->|"/clinica/**"| clinica

    %% REST entre servicios con OpenFeign
    citas -->|"REST (OpenFeign)"| medicos
    citas <-->|"REST (OpenFeign)"| pacientes
    clinica -->|"REST (OpenFeign)"| medicos
    clinica -->|"REST (OpenFeign)"| pacientes

    %% Una base de datos por servicio
    auth <--> authdb
    medicos <--> medicosdb
    citas <--> citasdb
    pacientes <--> pacientesdb
    clinica <--> clinicadb

    %% Infraestructura
    configsrv -->|"CONFIGURATION"| eurekasrv
    configsrv -->|"CONFIGURATION"| eco
    eurekasrv <-->|"registro y descubrimiento"| eco

    classDef claseCliente fill:#FFF5F7,stroke:#DD0031,stroke-width:2px,color:#222222
    classDef claseGateway fill:#FFF7E8,stroke:#F39C12,stroke-width:3px,color:#222222
    classDef claseSpring fill:#FFFFFF,stroke:#6DB33F,stroke-width:2px,color:#222222
    classDef claseBase fill:#336791,stroke:#1F4E79,color:#FFFFFF
    class cliente claseCliente
    class gateway claseGateway
    class auth,medicos,citas,pacientes,clinica,configsrv,eurekasrv claseSpring
    class authdb,medicosdb,citasdb,pacientesdb,clinicadb claseBase

    linkStyle 0 stroke:#2E9E44,stroke-width:3px
    linkStyle 1,2 stroke:#D93025,stroke-width:2px
    linkStyle 3,4,5,6,7 stroke:#E67E22,stroke-width:2px
    linkStyle 8,9,10,11 stroke:#3F51B5,stroke-width:2px
    linkStyle 12,13,14,15,16 stroke:#444444,stroke-width:1.5px
    linkStyle 17,18,19 stroke:#555555,stroke-width:2px
```

Mermaid ubica los nodos por su cuenta, así que Eureka y Config pueden salir arriba en vez de abajo. Las conexiones son las mismas que en el `.drawio`.

### Cómo leer el diagrama

| Color | Significado |
|---|---|
| Verde | Único acceso permitido: el frontend llama al gateway con `Authorization: Bearer <token>`. |
| Rojo punteado con X | Acceso directo a un microservicio: el `GatewayRequestFilter` del servicio responde 403 si falta el header `X-Gateway-Request`, y ese header solo lo agrega el gateway. |
| Naranja | Rutas del gateway. `lb://NOMBRE` significa que el gateway busca el servicio en Eureka y reparte la carga. |
| Azul | Llamadas REST entre microservicios con OpenFeign, por nombre de Eureka. |
| Negro | JDBC: cada servicio usa solo su propia base. |
| Gris | Infraestructura: registro en Eureka y configuración desde el Config Server. |

## Componentes y puertos

| Componente | Proyecto | Puerto | Base de datos (puerto en Compose) | Llama por OpenFeign a |
|---|---|---|---|---|
| API Gateway | SigclinMSGateway | 8080 | — | — |
| Auth | SigclinMSAuth | 8084 | `auth_db` (5433) | — |
| Médicos | SigclinMSMedicos | 8083 | `medicos_db` (5434) | — |
| Pacientes | SigclinMSPacientes | 8082 | `pacientes_db` (5435) | Citas |
| Citas | SigclinMSCitas | 8081 | `citas_db` (5436) | Médicos, Pacientes |
| Clínica | SigclinMSClinica | 8085 | `clinica_db` (5437) | Médicos, Pacientes |
| Eureka Server | SigclinMSEureka | 8761 | — | — |
| Config Server | SigclinMSConfig | 8888 | — | — |

Los puertos 5433 a 5437 son los que publica Docker Compose en la máquina. Dentro de la red de Compose o de Kubernetes, cada base escucha en el 5432.

### Rutas del gateway

Se definen en `SigclinMSConfig/src/main/resources/configurations/SigclinMSGateway.yaml`.

| Ruta pública (`localhost:8080`) | Destino | Ruta que recibe el servicio |
|---|---|---|
| `/auth/**` | `lb://SIGCLINMSAUTH` | `/api/auth/**` |
| `/medico/**` | `lb://SIGCLINMSMEDICOS` | `/api/medico/**` |
| `/paciente/**` | `lb://SIGCLINMSPACIENTES` | `/api/paciente/**` |
| `/cita/**` | `lb://SIGCLINMSCITAS` | `/api/cita/**` |
| `/clinica/**` | `lb://SIGCLINMSCLINICA` | `/api/clinica/**` |

A todas las rutas el gateway les agrega `X-Gateway-Request: true`.

## Guion de la exposición (6 diapositivas)

### Diapositiva 1. De monolito a microservicios

**En la diapositiva**

- SIGCLIN gestiona una clínica privada: usuarios y roles, médicos y horarios, pacientes, citas, recetas e historia clínica.
- Antes: un monolito Spring Boot con una sola base de datos.
- Ahora: 5 microservicios de negocio y 3 de infraestructura, con una base PostgreSQL por servicio.
- Despliegue local con Docker Compose y con Kubernetes. El frontend Angular habla solo con el gateway.

**Qué decir**

El encargo fue desacoplar el backend del curso en microservicios de negocio e incluir los microservicios de infraestructura. Presentamos la arquitectura (punto 1), cómo la implementamos (punto 2), los dos despliegues locales (puntos 3 y 4) y el ajuste del frontend (punto 5), y cerramos con una demostración.

### Diapositiva 2. Arquitectura (punto 1)

**En la diapositiva:** solo el diagrama exportado desde el `.drawio`, en grande.

**Qué señalar en el diagrama, en este orden**

1. **Cliente → API Gateway (flecha verde).** El frontend conoce una sola URL, `http://localhost:8080`. Cada petición lleva el JWT en `Authorization: Bearer`. En el gateway, `JwtAuthenticationFilter` valida el token y responde 401 si falta o no es válido; solo `/auth/login` y Swagger son públicos. El gateway también aplica CORS (solo `http://localhost:4200`).
2. **Flechas rojas con X.** Llamar directo a un microservicio no funciona: su `GatewayRequestFilter` responde 403 si no llega `X-Gateway-Request`, y ese header solo lo pone el gateway después de validar el JWT. En Kubernetes, además, los servicios son `ClusterIP` y no se ven desde fuera del clúster.
3. **Flechas naranjas.** Son las rutas reales del gateway. Por ejemplo, `/cita/**` va a `lb://SIGCLINMSCITAS` y llega al servicio como `/api/cita/**`. `lb://` indica que el gateway pregunta a Eureka dónde está el servicio. El gateway también pasa los datos del usuario (`X-User-Id`, `X-User-Email`, `X-User-Rol`) y la IP del cliente, que Clínica usa para su auditoría.
4. **Flechas azules (REST con OpenFeign).**
   - Citas consulta a Médicos (horarios, cupos libres, agenda) y a Pacientes (datos del paciente).
   - Clínica valida que el paciente y el médico existan antes de registrar una receta o una historia clínica.
   - La flecha Citas–Pacientes es doble porque Pacientes también llama a Citas para mostrar el historial de citas de un paciente.
5. **Columna de bases de datos.** Es el patrón *database per service*: cada servicio tiene su PostgreSQL 16 y nadie lee la base de otro. Si un servicio necesita datos ajenos, los pide por REST.
6. **Abajo, infraestructura.** Los 5 microservicios se registran en **Eureka** y el gateway y los clientes Feign los encuentran por nombre. El **Config Server** entrega la configuración de los 7 componentes, Eureka incluido (flechas `CONFIGURATION`).

### Diapositiva 3. Implementación (punto 2)

**En la diapositiva**

| Microservicio | Puerto | Responsabilidad |
|---|---|---|
| Auth | 8084 | Login y JWT, usuarios con sus datos de persona, roles y módulos |
| Médicos | 8083 | Médicos y horarios |
| Pacientes | 8082 | Pacientes y su historial de citas (consultado a Citas) |
| Citas | 8081 | Citas, calendario, cupos libres, agenda semanal y reportes |
| Clínica | 8085 | Recetas con firma SHA-256, historia clínica y auditoría |

- Infraestructura: Spring Cloud Gateway (WebFlux), Eureka Server y Config Server.
- Stack: Java 21, Spring Boot 4.0, Spring Cloud 2025.1, OpenFeign y PostgreSQL 16.

**Qué decir**

- Separamos por capacidad de negocio, siguiendo los módulos que ya tenía el monolito. Cada servicio es dueño de sus tablas.
- Entre servicios usamos REST con OpenFeign, siempre por nombre de Eureka y nunca por IP.
- Si un servicio del que se depende no responde, las operaciones que necesitan sus datos (por ejemplo, registrar una cita o una receta) responden 503 en vez de un 500 genérico. Los listados salen igual, solo que sin los datos anidados. Si el paciente o el médico no existe, Citas y Clínica responden 400.
- Todos los servicios devuelven los errores con el mismo formato JSON (`message`), y el frontend lo muestra tal cual.
- La entidad Persona quedó en Auth. Si preguntan por qué, ver [la respuesta preparada](#por-qué-personacontroller-quedó-dentro-de-auth).

### Diapositiva 4. Docker Compose (punto 3)

**En la diapositiva**

- 13 contenedores: 5 PostgreSQL 16, `config-server`, `eureka-server`, 5 microservicios y `gateway`.
- Arranque en 3 fases, con healthchecks y `depends_on: condition: service_healthy`:
  1. Las 5 bases y `config-server`.
  2. `eureka-server`.
  3. Los 5 microservicios y el gateway.
- Imágenes `sigclin/<servicio>:1.0` (las mismas que usa Kubernetes) y 5 volúmenes con los datos.
- Un solo comando: `docker compose up -d --wait`. En nuestra prueba, los 13 quedaron *healthy* en unos 4 minutos.

**Qué decir**

- El orden importa porque cada servicio lee su configuración del Config Server al arrancar y luego se registra en Eureka.
- El healthcheck de PostgreSQL usa TCP para que una base no se marque como lista mientras aún carga sus scripts SQL.
- Los microservicios y el gateway reportan su estado con `/actuator/health`. Citas lo expone en el puerto 8881.
- Para mostrar: `docker compose ps` con todo *healthy* y el panel de Eureka con los 5 servicios.

### Diapositiva 5. Kubernetes local (punto 4)

**En la diapositiva**

- Kubernetes de Docker Desktop, namespace `sigclin`.
- 17 manifiestos en `k8s/`, que crean 40 objetos: 13 Deployments, 13 Services, 5 PersistentVolumeClaims, 6 ConfigMaps, 2 Secrets y el Namespace.
- El gateway y Eureka son `LoadBalancer` (`localhost:8080` y `localhost:8761`). Todo lo demás es `ClusterIP`, visible solo dentro del clúster.
- Los `initContainers` reproducen el orden de arranque de Compose. Cada pod tiene probes de *startup*, *liveness* y *readiness*.
- Un solo comando: `kubectl apply -f k8s/`. En nuestra prueba quedó disponible en unos 3,5 minutos.

**Qué decir**

- Usamos las mismas imágenes que en Compose (`imagePullPolicy: Never`, porque son locales).
- Los scripts SQL de `db/` se cargan desde ConfigMaps, que se generan con `k8s/tools/GenerarSqlConfigMaps.java`.
- Las credenciales de las bases y la clave del JWT van en Secrets, con valores solo para desarrollo.
- Dos problemas reales que resolvimos (están en la guía de despliegue):
  - El antivirus AVG interceptaba el HTTPS de `kubectl` y daba un error `x509`.
  - Justo después de arrancar, el primer login podía dar 503 hasta que el gateway viera a Auth en Eureka. Ahora el gateway refresca el registro cada 5 s.

### Diapositiva 6. Frontend y demostración (punto 5)

**En la diapositiva**

- En `environment.ts`, `url` apunta a `http://localhost:8080`, el gateway (se quitó el `/api/v1` del monolito).
- Los servicios Angular usan las rutas del gateway: `/auth`, `/medico`, `/paciente`, `/cita` y `/clinica`.
- Un interceptor agrega `Authorization: Bearer <token>` a cada petición. `SessionService` lee del token el rol, los módulos, los nombres y el `personaId`.
- Los mensajes de error del backend (`err.error.message`) se muestran con un helper común.

**Demostración (unos 3 minutos)**

1. `docker compose ps` (13 *healthy*) o `kubectl get pods -n sigclin` (13 *Running*).
2. Abrir `http://localhost:8761`: los 5 microservicios aparecen registrados.
3. En el frontend: login, pacientes, una cita nueva (los cupos libres salen de Médicos vía Feign) y una receta.
4. `curl -i http://localhost:8080/cita/all` responde 401, porque no lleva token.
5. `curl -i http://localhost:8084/api/auth/roles` responde 403, porque es una llamada directa sin pasar por el gateway. Esto se prueba con Compose; en Kubernetes ese puerto ni siquiera está expuesto.

**Conclusiones**

- Cada servicio se despliega, escala y falla por separado, y tiene su propia base.
- El gateway concentra la seguridad (CORS y JWT) y es la única puerta de entrada.
- El mismo conjunto de imágenes corre en Docker Compose y en Kubernetes sin cambios de código.

## Preguntas probables y cómo responder

### ¿Por qué PersonaController quedó dentro de Auth?

**Respuesta corta:** en SIGCLIN, una Persona es la identidad de un usuario del sistema. Solo la usa Usuario, se crea en la misma operación que el usuario y sus datos van dentro del token. Por eso pertenece al mismo contexto que el login, los roles y los módulos, que es Auth.

**Si piden más detalle**

- **Solo Usuario la usaba.** En el monolito, la única entidad con relación a `Persona` era `Usuario`. Pacientes y Médicos guardan sus propios datos y no la usan.
- **Se guarda junto con el usuario, en una sola transacción.** `UsuarioService` valida que el número de documento no se repita, guarda la persona y luego el usuario. Si Persona fuera otro microservicio, crear un usuario exigiría dos llamadas remotas y una transacción distribuida (con compensación si falla la segunda) para un solo formulario.
- **El token la necesita.** El JWT lleva `names` y `personaId`, que se arman desde la Persona. Con un servicio aparte, el login dependería de que ese otro servicio esté arriba.
- **No hace falta un controlador propio.** El `PersonaController` del monolito solo tenía `GET` y `POST` en `/api/v1/personas`, y el frontend nunca los llamó. Las personas se gestionan con `/auth/usuarios`, cuyo cuerpo ya trae `nombre`, `apellido`, `numeroDocumento` y `correo`. La tabla `persona` vive en `auth_db`.
- **Es una decisión consciente.** Si más adelante Pacientes y Médicos tuvieran que compartir un registro único de personas, ahí sí convendría separarlo en su propio microservicio.

### ¿Para qué sirve el API Gateway?

Es la única puerta de entrada. El frontend conoce una sola URL, y en un solo lugar se resuelven CORS, la validación del JWT y el enrutamiento. Los microservicios quedan escondidos detrás del gateway.

### ¿Qué impide llamar directo a un microservicio?

El `GatewayRequestFilter` de cada servicio, que responde 403 si no llega `X-Gateway-Request`. En Kubernetes, además, los servicios son `ClusterIP` y no se alcanzan desde fuera.

Si insisten, conviene ser honestos sobre el límite: en Compose los puertos de los servicios están publicados para poder depurar, y alguien en la misma máquina podría falsificar ese header. En producción no se publicarían esos puertos, se usarían políticas de red o mTLS, o cada servicio validaría también el JWT.

### ¿Por qué una base de datos por servicio?

Cada servicio es dueño de su modelo. Se puede cambiar el esquema, desplegar o escalar sin coordinar con los demás, y un fallo en una base no tumba todo el sistema. A cambio, no hay *joins* entre bases: Citas obtiene el nombre del médico y del paciente por REST.

### ¿Qué pasa si se cae un microservicio?

Lo demás sigue funcionando. Por ejemplo, si cae Clínica, las citas y los pacientes siguen operando. Quien depende del servicio caído captura el error de Feign:

- Si necesita ese dato para operar (registrar una cita o una receta, o ver el historial de citas de un paciente), responde 503 (servicio no disponible) en vez de un 500 genérico.
- En los listados de Citas y Clínica la respuesta sale igual, solo que sin los datos anidados del médico o del paciente.

### Si Kubernetes ya tiene DNS, ¿para qué Eureka?

Para que el mismo código y las mismas imágenes funcionen igual en Docker Compose y en Kubernetes. El gateway y los clientes Feign buscan los servicios por nombre (`lb://SIGCLINMSCITAS`) y nunca usan IPs. Además, el encargo pedía microservicios de infraestructura. En un clúster real se podría reemplazar Eureka por el descubrimiento nativo de Kubernetes.

### ¿Para qué el Config Server?

Centraliza la configuración de los 7 componentes en `SigclinMSConfig/src/main/resources/configurations/`. Cada uno la lee al arrancar con `spring.config.import`, de modo que para cambiar una ruta o un parámetro no hay que recompilar: basta con reiniciar el servicio.

### ¿Por qué HTTP y no HTTPS?

Porque es un despliegue local de desarrollo. En producción, el TLS se termina en el gateway o en un Ingress, y el JWT solo debería viajar por HTTPS. El diagrama lo indica junto a la flecha verde.
