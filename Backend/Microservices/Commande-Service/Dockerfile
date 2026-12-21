FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY Microservices/Commande-Service/pom.xml ./pom.xml
COPY Microservices/Commande-Service/src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
EXPOSE 8081
HEALTHCHECK --interval=10s --timeout=3s --start-period=45s --retries=12 \
    CMD curl --fail --silent http://127.0.0.1:8081/actuator/health | grep -q '"status":"UP"'
ENTRYPOINT ["java", "-jar", "app.jar"]
