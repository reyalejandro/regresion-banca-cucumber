# Imagen que ejecuta la suite: Maven + JDK 17, sin navegador (usa el Selenium Grid de docker-compose).
FROM maven:3.9-eclipse-temurin-17

# curl para esperar a que el banco y el Grid estén listos
RUN command -v curl >/dev/null || (apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*)

# Usuario sin privilegios: las pruebas no necesitan root
RUN useradd --create-home qa
USER qa
WORKDIR /home/qa/app

# Dependencias primero: esta capa se cachea mientras no cambie el pom
COPY --chown=qa pom.xml .
RUN mvn -B -q dependency:go-offline

COPY --chown=qa src ./src
COPY --chown=qa scripts ./scripts

ENTRYPOINT ["bash", "scripts/ejecutar.sh"]
