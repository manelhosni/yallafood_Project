# Config Server

The Config Server uses Spring Boot 3.2.5, Java 17, and Spring Cloud 2023.0.4. It reads its native configuration repository from `src/main/resources/config-repo/` and does not register with Eureka, so it can start independently.

Run it from the repository root in PowerShell (the repository keeps Maven wrappers in its existing service modules):

```powershell
.\Backend\Eureka-Server\mvnw.cmd -f Backend\Config-Server\pom.xml spring-boot:run
```

The server listens on port 8888. Check `http://localhost:8888/actuator/health` and request a configuration with `http://localhost:8888/COMMANDE-SERVICE/default`.

The implemented applications are `API-GATEWAY`, `EUREKA-SERVER`, `COMMANDE-SERVICE`, `NOTIFICATION-SERVICE`, `MENU-SERVICE`, `RESTAURANT-SERVICE`, `livraison-service`, and `ADMIN-DASHBOARD`. `Utilisateur-Service` is not present as an application in this checkout, so no configuration is fabricated for it.

Clients use an optional `spring.config.import` and retain their local properties for fallback. In Docker Compose, `CONFIG_SERVER_URI` points to `http://config-server:8888`; database URLs and credentials remain in each service's local configuration. Shared RabbitMQ and Keycloak settings use environment placeholders. If `Backend/.env` does not exist, copy `Backend/.env.example` and set local values; if it already exists, add only missing variables without replacing it. Never commit the `.env` file.
