FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY Microservices/Menu-Service/pom.xml .
COPY Microservices/Menu-Service/src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
