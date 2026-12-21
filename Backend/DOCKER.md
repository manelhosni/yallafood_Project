# Docker Compose YallaFood

`docker-compose.yml` est le Compose principal et démarre la pile locale complète. Exécuter les commandes depuis `Backend`. Ne pas le combiner avec les fichiers Keycloak-only ou Killer Coda : ils réutilisent certains noms de conteneurs, ports et volumes.

## Configuration et démarrage

```powershell
Set-Location Backend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Ne pas remplacer un `.env` existant : fusionner les variables manquantes depuis `.env.example`. Renseigner les valeurs locales de `DB_PASSWORD`, `RABBITMQ_PASSWORD`, `KEYCLOAK_ADMIN`, `KEYCLOAK_ADMIN_PASSWORD`, `KEYCLOAK_DASHBOARD_CLIENT_SECRET`, `MYSQL_PASSWORD` et `MYSQL_ROOT_PASSWORD`. Le secret Dashboard doit correspondre au client `yallafood-dashboard` du realm importé. `.env` est ignoré par Git.

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs -f
```

### Restaurant-Service depuis IntelliJ

Spring Boot ne charge pas automatiquement `Backend/.env` lors d'un lancement IntelliJ. Dans **Run/Debug Configurations > Environment variables**, renseigner `DB_HOST=localhost`, `DB_PORT=5432`, `DB_NAME=restaurant_db`, `DB_USERNAME=postgres`, `DB_PASSWORD` avec la valeur locale de `Backend/.env`, et `SPRING_JPA_HIBERNATE_DDL_AUTO=update`. Garder la configuration Run/Debug locale (ne pas la partager ni la stocker comme fichier de projet) pour ne pas versionner le mot de passe. Docker Compose fournit ces paramètres au conteneur et utilise `postgres` comme hôte PostgreSQL interne.

Des JVM locales peuvent occuper les ports 8081, 8082, 8084, 8085 et 8761. `.env.example` propose donc des ports hôte distincts (18081, 18082, 18084, 18085 et 18761), sans modifier les ports internes des conteneurs. Si `.env` existe déjà, fusionner aussi ces variables depuis `.env.example` ; elles évitent les conflits lors des redémarrages.

```powershell
Set-Location Backend
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

Les variables de ports ne changent que les ports hôte; les communications inter-conteneurs gardent les ports des services, par exemple `http://eureka-server:8761/eureka/`. `API-Gateway` et Admin Dashboard restent sur leurs ports hôte attendus 8087 et 8090. MySQL est publié sur 3307 pour éviter le conflit local du port 3306; il reste sur `mysql:3306` dans Docker. Notification-Service utilise TLS vérifié. Au premier démarrage, `mysql-certs-init` prépare le volume CA monté en lecture seule par le service.

## Arrêt, reconstruction et diagnostic

```powershell
docker compose down
docker compose build --no-cache
docker compose logs -f config-server eureka-server api-gateway
docker compose ps
```

`docker compose down` conserve les volumes. Ne pas ajouter `-v` sauf si la suppression des données PostgreSQL, MongoDB, MySQL, RabbitMQ et Keycloak est explicitement voulue. `mysql-certs-init` est un service ponctuel qui se termine après avoir préparé le volume de certificats.

## Services et URLs

| Service | URL/port hôte | Adresse interne |
|---|---|---|
| Config Server | `http://localhost:8888` | `http://config-server:8888` |
| Eureka | `http://localhost:18761` | `http://eureka-server:8761/eureka/` |
| API Gateway | `http://localhost:8087` | `http://api-gateway:8087` |
| Commande-Service | `http://localhost:18081` | `http://commande-service:8081` |
| Restaurant-Service | `http://localhost:18082` | `http://restaurant-service:8082` |
| Livraison-Service | `http://localhost:18084` | `http://livraison-service:8084` |
| Menu-Service | `http://localhost:18085` | `http://menu-service:8085` |
| Notification-Service | `http://localhost:18088` | `http://notification-service:8088` |
| Admin Dashboard | `http://localhost:8090` | `http://admin-dashboard:8090` |
| Keycloak | `http://localhost:8089` | `http://keycloak:8080` |
| RabbitMQ AMQP / Management | `localhost:5672` / `http://localhost:15672` | `rabbitmq:5672` |
| PostgreSQL | `localhost:5432` | `postgres:5432` |
| MongoDB | `localhost:27017` | `mongodb:27017` |
| MySQL | `localhost:3307` | `mysql:3306` |

Keycloak conserve l'issuer public `http://localhost:8089/realms/yallafood`; les resource servers Spring utilisent `http://keycloak:8080/...` pour les JWK. Admin Dashboard garde l'issuer public, avec les endpoints token, user-info et JWK internes. Notification-Service s'inscrit à Eureka par son intégration REST Node et annonce son IP de conteneur; il n'utilise pas Spring Cloud Config Client.

Vérifications Config Server :

- `http://localhost:8888/actuator/health`
- `http://localhost:8888/COMMANDE-SERVICE/default`
- `http://localhost:8888/API-GATEWAY/default`

La Gateway expose l'interface Swagger agrégée à `http://localhost:8087/swagger-ui.html` et les spécifications OpenAPI suivantes :

- `http://localhost:8087/v3/api-docs/commande-service`
- `http://localhost:8087/v3/api-docs/restaurant-service`
- `http://localhost:8087/v3/api-docs/menu-service`
- `http://localhost:8087/v3/api-docs/livraison-service`
- `http://localhost:8087/v3/api-docs/notification-service`

Admin Dashboard n'a pas de dépendance OpenAPI. Aucun module `UTILISATEUR-SERVICE` n'existe dans le projet.

## Images et variantes Compose

Pour publier les images applicatives, définir `DOCKERHUB_USERNAME`, puis :

```powershell
docker login
docker compose build
docker compose push config-server eureka-server api-gateway commande-service restaurant-service menu-service livraison-service notification-service admin-dashboard
```

`docker-compose.keycloak.yml` sert uniquement à démarrer Keycloak isolément. `docker-compose.killer-coda.yml` est la variante historique préconstruite et ne représente pas la pile locale complète. Ne pas les lancer simultanément avec le Compose principal.

## Persistance et readiness

PostgreSQL, MongoDB, MySQL, RabbitMQ et Keycloak utilisent des volumes nommés. Les healthchecks sont définis pour ces bases, RabbitMQ, Keycloak, Eureka, Config Server et les services applicatifs disposant d'Actuator. Admin Dashboard ne dépend pas d'Actuator; Docker ne lui rapporte donc pas d'état de santé. Commande conserve H2 mémoire; Restaurant utilise PostgreSQL; Menu utilise MongoDB; le POM Livraison ne déclare pas de base; Notification utilise MySQL `notification_db`.
