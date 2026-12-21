FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY Config-Server/pom.xml ./pom.xml
COPY Config-Server/src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/target/Config-Server-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8888
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=12 \
    CMD curl --fail --silent http://127.0.0.1:8888/actuator/health | grep -q '"status":"UP"'
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
