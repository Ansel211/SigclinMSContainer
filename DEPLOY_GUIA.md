# Guía de despliegue local de SIGCLIN

SIGCLIN se puede levantar de dos formas, con las mismas imágenes y los mismos puertos:

- **Punto 3 – Docker Compose:** `docker-compose.yml` en la raíz.
- **Punto 4 – Kubernetes local (Docker Desktop):** manifiestos en `k8s/`.

En los dos casos el frontend sigue apuntando a `http://localhost:8080` (el Gateway), así que no hay que cambiar nada en Angular.

Todos los comandos se ejecutan **desde la raíz de `SigclinMSContainer`**, salvo los del frontend. Están escritos para PowerShell (Windows). Cuando cambian en Git Bash, Linux o macOS, se indica.

## Arquitectura y puertos

```
Navegador (Angular, http://localhost:4200)
        │
        ▼
  gateway :8080  ── valida el JWT y busca los servicios en eureka-server :8761
        ├─ /auth/**      → auth-service :8084       → postgres-auth
        ├─ /medico/**    → medicos-service :8083    → postgres-medicos
        ├─ /paciente/**  → pacientes-service :8082  → postgres-pacientes
        ├─ /cita/**      → citas-service :8081      → postgres-citas
        └─ /clinica/**   → clinica-service :8085    → postgres-clinica
  Todos leen su configuración de config-server :8888
```

| Componente | Nombre interno (Compose y Kubernetes) | Puerto | Acceso desde tu PC |
|---|---|---|---|
| API Gateway | `gateway` | 8080 | http://localhost:8080 (Compose y Kubernetes) |
| Eureka | `eureka-server` | 8761 | http://localhost:8761 (Compose y Kubernetes) |
| Config Server | `config-server` | 8888 | Solo con Compose |
| Auth | `auth-service` | 8084 | Solo con Compose; en Kubernetes es interno |
| Médicos | `medicos-service` | 8083 | Solo con Compose |
| Pacientes | `pacientes-service` | 8082 | Solo con Compose |
| Citas | `citas-service` | 8081 (actuator en 8881) | Solo con Compose |
| Clínica | `clinica-service` | 8085 | Solo con Compose |
| 5 bases PostgreSQL | `postgres-auth`, `postgres-medicos`, `postgres-pacientes`, `postgres-citas`, `postgres-clinica` | 5432 | Compose las publica en 5433–5437 |

Los servicios se encuentran entre sí **por nombre** (por ejemplo `postgres-auth` o `eureka-server`) y reciben esos nombres por variables de entorno. Son los mismos nombres en Compose y en Kubernetes.

### Orden de arranque

| Fase | Qué arranca | Docker Compose | Kubernetes |
|---|---|---|---|
| 1 | Las 5 bases y `config-server` | Sin dependencias | Sin espera |
| 2 | `eureka-server` | `depends_on` con `service_healthy` de las 5 bases y del config-server | El initContainer `esperar-dependencias` espera a las 5 bases y al config-server |
| 3 | Los 5 microservicios de negocio y `gateway` | `depends_on` de su base, del config-server y de Eureka | El initContainer espera a su base, al config-server y a Eureka |

Una base cuenta como lista solo cuando acepta conexiones TCP, es decir, cuando ya terminó de cargar sus scripts SQL.

## 0. Requisitos

- **Docker Desktop** (en Windows, con WSL 2), con al menos 6 GB de RAM disponibles: son 8 JVM y 5 bases.
- **JDK 21** para compilar con `mvnw` (`java -version`).
- **Node.js** para el frontend.
- **Solo para el Punto 4:** Kubernetes activado en Docker Desktop (paso 3.1). Docker Desktop ya trae `kubectl`.
- Internet la primera vez, para descargar `postgres:16-alpine` y `eclipse-temurin:21-jre-alpine`.

## 1. Compilar los jars y construir las imágenes (paso común)

Los `Dockerfile` copian `target/*-SNAPSHOT.jar`, así que primero hay que compilar cada módulo. Los tests se saltan porque los de arranque de Auth y Médicos necesitan una base real.

**PowerShell:**

```powershell
$modulos = 'SigclinMSConfig','SigclinMSEureka','SigclinMSAuth','SigclinMSMedicos','SigclinMSPacientes','SigclinMSCitas','SigclinMSClinica','SigclinMSGateway'
foreach ($m in $modulos) {
  Push-Location $m
  .\mvnw.cmd -q clean package -DskipTests
  $ok = $LASTEXITCODE -eq 0
  Pop-Location
  if (-not $ok) { throw "Falló la compilación de $m" }
}
```

**Git Bash, Linux o macOS:**

```bash
for m in SigclinMSConfig SigclinMSEureka SigclinMSAuth SigclinMSMedicos SigclinMSPacientes SigclinMSCitas SigclinMSClinica SigclinMSGateway; do
  (cd "$m" && sh mvnw -q clean package -DskipTests) || { echo "Falló $m"; break; }
done
```

Luego construye las 8 imágenes. Compose las etiqueta como `sigclin/<servicio>:1.0`, y Kubernetes usa esas mismas:

```powershell
docker compose build
docker image ls --filter "reference=sigclin/*"
```

Deben aparecer 8 imágenes `sigclin/...` con la etiqueta `1.0`.

## 2. Punto 3: despliegue con Docker Compose

```powershell
docker compose up -d
docker compose ps
```

La primera vez tarda entre 2 y 4 minutos. Repite `docker compose ps` hasta que los 13 contenedores digan `healthy`. Para ver los logs de un servicio: `docker compose logs -f gateway`.

### Verificación

1. **Eureka:** abre http://localhost:8761. Deben aparecer 5 aplicaciones: `SIGCLINMSAUTH`, `SIGCLINMSMEDICOS`, `SIGCLINMSPACIENTES`, `SIGCLINMSCITAS` y `SIGCLINMSCLINICA`. El gateway no se registra porque solo consulta el registro.
2. **Login y consultas a través del Gateway** (PowerShell):

   ```powershell
   $login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/auth/login -ContentType 'application/json' -Body '{"email":"admin@sigclin.com","password":"123456"}'
   $h = @{ Authorization = "Bearer $($login.token)" }
   Invoke-RestMethod -Uri http://localhost:8080/paciente/all -Headers $h
   Invoke-RestMethod -Uri http://localhost:8080/clinica/recetas -Headers $h
   ```

   Con curl (Git Bash, Linux o macOS):

   ```bash
   TOKEN=$(curl -s -X POST http://localhost:8080/auth/login -H 'Content-Type: application/json' -d '{"email":"admin@sigclin.com","password":"123456"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
   curl -s http://localhost:8080/paciente/all -H "Authorization: Bearer $TOKEN"
   ```

   Sin token, el Gateway responde `401`.
3. **Frontend (Punto 5)**, en la carpeta `ClinicaPrivada-SIGCLIN-frontend`:

   ```powershell
   npm install   # solo la primera vez
   npm start
   ```

   Abre http://localhost:4200 e inicia sesión con `admin@sigclin.com` / `123456`. `npm start` genera `environment.ts` desde `.env` (`BACKEND_URL=http://localhost:8080`).

### Apagar

```powershell
docker compose down      # borra los contenedores y conserva los datos
docker compose down -v   # también borra los volúmenes con los datos
```

Los scripts SQL solo se cargan cuando el volumen de la base está vacío. Si cambian los scripts de `db/` o `postgres-init/`, usa `docker compose down -v` antes de volver a levantar. **Esto borra los datos de las bases de los contenedores.**

## 3. Punto 4: despliegue con Kubernetes local (Docker Desktop)

### 3.1 Activar Kubernetes

1. En Docker Desktop, ve a **Settings → Kubernetes → Enable Kubernetes**. En las versiones nuevas se hace desde la vista **Kubernetes → Create cluster**.
2. Elige el tipo de clúster **kubeadm** (un solo nodo). Comparte las imágenes con Docker, así que no hace falta un registro de imágenes.
   - Si usas **kind**, activa antes **Settings → General → "Use containerd for pulling and storing images"**. Sin eso, el clúster no ve las imágenes locales y los pods quedan en `ErrImageNeverPull`.
3. Comprueba que `kubectl` apunta a Docker Desktop:

   ```powershell
   kubectl config use-context docker-desktop
   kubectl get nodes
   ```

### 3.2 Preparar

- Las imágenes tienen que existir: haz el paso 1 (jars y `docker compose build`).
- Libera los puertos 8080 y 8761 si Compose está corriendo: `docker compose down`.

### 3.3 Desplegar

```powershell
kubectl apply -f k8s/
kubectl get pods -n sigclin -w
```

`kubectl apply -f k8s/` aplica los archivos en orden alfabético:

| Archivo | Contenido |
|---|---|
| `00-namespace.yaml` | Namespace `sigclin` |
| `01-configmap.yaml` | Variables comunes: URL del config-server y de Eureka, probes y memoria de la JVM |
| `02-secrets.yaml` | Credenciales de PostgreSQL y `TOKEN_JWT_SECRET` |
| `03-postgres-init-sql.yaml` | Los scripts SQL de cada base, generados desde `db/` y `postgres-init/` |
| `10-` a `14-postgres-*.yaml` | Por cada base: PersistentVolumeClaim, Deployment y Service ClusterIP |
| `20-config-server.yaml` | Deployment y Service ClusterIP |
| `21-eureka-server.yaml` | Deployment y Service LoadBalancer en el puerto 8761 |
| `30-` a `34-*-service.yaml` | Los 5 microservicios: Deployment y Service ClusterIP |
| `40-gateway.yaml` | Deployment y Service LoadBalancer en el puerto 8080 |

Mientras un pod espera a sus dependencias aparece como `Init:0/1`. La primera vez el despliegue completo tarda entre 3 y 5 minutos. Sal de `-w` con `Ctrl+C`, o espera a que todo esté disponible:

```powershell
kubectl wait --for=condition=Available deployment --all -n sigclin --timeout=600s
```

### 3.4 Verificar

```powershell
kubectl get pods -n sigclin
kubectl get svc -n sigclin
```

- Los 13 pods deben estar `1/1 Running`.
- `gateway` y `eureka-server` deben ser de tipo `LoadBalancer`, con `EXTERNAL-IP` igual a `localhost`.

Después repite las mismas pruebas del Punto 3: Eureka en http://localhost:8761, login por http://localhost:8080 y el frontend con `npm start`.

Si `EXTERNAL-IP` se queda en `<pending>`, publica los puertos con port-forward, cada comando en su propia terminal:

```powershell
kubectl port-forward -n sigclin svc/gateway 8080:8080
kubectl port-forward -n sigclin svc/eureka-server 8761:8761
```

Los dos Services también tienen NodePort fijo: `30080` para el gateway y `30761` para Eureka.

### 3.5 Comandos útiles

```powershell
kubectl get all -n sigclin                                             # todo lo desplegado
kubectl logs -n sigclin deploy/auth-service                            # logs de un servicio
kubectl logs -n sigclin deploy/auth-service -c esperar-dependencias    # qué está esperando el pod
kubectl describe pod -n sigclin -l app=auth-service                    # eventos: imagen, probes, memoria
kubectl rollout restart -n sigclin deploy/auth-service                 # reiniciar un servicio
```

Para publicar un cambio de código en un servicio:

1. Vuelve a compilar su jar (paso 1, solo ese módulo).
2. Ejecuta `docker compose build auth-service`.
3. Ejecuta `kubectl rollout restart -n sigclin deploy/auth-service`.

### 3.6 Borrar

```powershell
kubectl delete -f k8s/
```

Este comando también borra los PersistentVolumeClaims, es decir, los datos. Equivale a `kubectl delete namespace sigclin`. En el siguiente `kubectl apply -f k8s/` las bases se vuelven a crear con los scripts SQL.

### 3.7 Si cambian los scripts SQL

`k8s/03-postgres-init-sql.yaml` se genera desde `db/` y `postgres-init/`; no lo edites a mano. Después de cambiar un script:

```powershell
java k8s/tools/GenerarSqlConfigMaps.java
kubectl delete namespace sigclin   # los scripts solo se cargan en volúmenes vacíos; borra los datos
kubectl apply -f k8s/
```

### 3.8 Credenciales

`k8s/02-secrets.yaml` tiene credenciales **solo para desarrollo local**. La clave JWT de Kubernetes es distinta de la de `docker-compose.yml`, así que un token de un entorno no sirve en el otro.

Para cambiar la clave JWT:

1. Edita el archivo y aplícalo con `kubectl apply -f k8s/02-secrets.yaml`.
2. Reinicia los dos servicios que la usan: `kubectl rollout restart -n sigclin deploy/auth-service deploy/gateway`.

## Problemas frecuentes

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| Pod en `ErrImageNeverPull` | La imagen no está en el nodo | Haz el paso 1. En el modo kind, activa el containerd image store (3.1) |
| Pod en `Init:0/1` mucho tiempo | Sigue esperando una dependencia | `kubectl logs -n sigclin deploy/<nombre> -c esperar-dependencias` |
| Pod en `Pending` | Falta memoria en el nodo | Da más memoria a Docker Desktop o WSL 2 |
| `CrashLoopBackOff` u `OOMKilled` | Error al arrancar o falta de memoria | `kubectl logs -n sigclin deploy/<nombre> --previous` y `kubectl describe pod ...` |
| `dependency failed to start: container ... is unhealthy` (Compose) | Ese contenedor no pasó su healthcheck | `docker compose logs <servicio>` |
| `port is already allocated` en 8080 o 8761 | Compose y Kubernetes compiten por el puerto | Apaga uno: `docker compose down` o `kubectl delete -f k8s/` |
| El login falla o faltan datos después de cambiar `db/` | El volumen conserva la base anterior | Compose: `docker compose down -v`. Kubernetes: sección 3.7 |
| `kubectl` falla con `x509: certificate signed by unknown authority`, a veces sí y a veces no | El antivirus AVG (análisis HTTPS del Escudo web) intercepta la conexión a `https://kubernetes.docker.internal:6443` y presenta su propio certificado, que kubectl rechaza | En AVG, agrega una excepción para `https://kubernetes.docker.internal:6443` o desactiva el análisis HTTPS mientras usas Kubernetes, y prueba `kubectl get pods -n sigclin` varias veces. Arreglo rápido desde Git Bash: `echo \| openssl s_client -connect kubernetes.docker.internal:6443 >/dev/null 2>&1` y repite el comando; AVG deja pasar la conexión por unos minutos |
| Justo después de levantar todo, el login u otra llamada responde `503` y el log del gateway dice `No servers available for service: ...` | El gateway todavía no ve en su copia del registro de Eureka el servicio recién registrado | Espera unos segundos y reintenta. Eureka publica los registros nuevos cada 30 s y el gateway los lee cada 5 s (`EUREKA_CLIENT_REGISTRYFETCHINTERVALSECONDS=5` y `SPRING_CLOUD_LOADBALANCER_CACHE_TTL=5s`), así que la espera es de unos 40 s como máximo |
