# Pipeline Jenkins: Build + SonarQube + Pruebas Unitarias

## 1. Levantar Jenkins y SonarQube
```bash
docker compose -f ci/jenkins/docker-compose.yml up -d --build
docker exec proyecto-final-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```
- Jenkins: http://localhost:8080 → pega la contraseña → "Install suggested plugins" → crea tu usuario.
- SonarQube: http://localhost:9000 → `admin` / `admin` → cambia la clave.

## 2. Token de SonarQube
SonarQube → (avatar) My Account → Security → Generate Token (tipo *Global Analysis Token*). Cópialo.

## 3. Conectar Jenkins con SonarQube
1. Manage Jenkins → Credentials → System → Global → Add Credentials
   - Kind: **Secret text**, Secret: *token de Sonar*, ID: `sonar-token`
2. Manage Jenkins → System → **SonarQube servers** → Add
   - Name: `SonarQube` (debe coincidir con el Jenkinsfile)
   - Server URL: `http://sonarqube:9000`
   - Token: `sonar-token`
3. SonarQube → Administration → Configuration → Webhooks → Create
   - URL: `http://jenkins:8080/sonarqube-webhook/` (necesario para el *Quality Gate*)

## 4. Crear el job
New Item → **Pipeline** → nombre `PROYECTO-FINAL`
- Build Triggers: marcar **GitHub hook trigger for GITScm polling**
- Pipeline → Definition: *Pipeline script from SCM* → Git
  - URL: `https://github.com/DiegoR-U/PROYECTO-FINAL.git`
  - Branch: `*/development` (o `*/feature/cicd-pipeline` mientras se prueba)
  - Script Path: `Jenkinsfile`

## 5. Disparo por commit (webhook de GitHub)
GitHub no puede llegar a `localhost`, así que exponer Jenkins con ngrok:
```bash
ngrok http 8080
```
Repo → Settings → Webhooks → Add webhook
- Payload URL: `https://<tu-subdominio>.ngrok-free.app/github-webhook/`
- Content type: `application/json`, evento: *Just the push event*

Sin webhook, el `pollSCM` del Jenkinsfile revisa el repo cada 5 minutos.

## Qué hace cada etapa
| Etapa | Comando | Resultado |
|---|---|---|
| Construcción (Gradle) | `compileJava compileTestJava`, `bootJar jar` | Dependencias resueltas, código compilado, JAR archivado |
| Pruebas Unitarias | `./gradlew unitTest jacocoUnitTestReport` | Reporte JUnit + cobertura JaCoCo en Jenkins |
| Análisis Estático | `./gradlew sonar` | Proyecto `proyecto-final-ingsoft2` en SonarQube |
| Quality Gate | `waitForQualityGate` | Estado del Quality Gate en el pipeline |

`unitTest` excluye los tests que necesitan MySQL/Elasticsearch/RabbitMQ, los de Spring Boot (`apps`) y los de Selenium; esos van en etapas posteriores.

Probar localmente sin Jenkins:
```bash
./gradlew clean bootJar unitTest
```
