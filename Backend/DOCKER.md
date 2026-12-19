# Docker : Menu-Service et Restaurant-Service

Depuis `Backend`, le Compose local construit les quatre applications nécessaires :
Eureka, la Gateway, Menu-Service et Restaurant-Service. PostgreSQL, MongoDB,
RabbitMQ et Keycloak sont également démarrés. Les services partagent le réseau
`yallafood-network` ; les conteneurs utilisent leurs noms DNS, pas `localhost`.

## Préparer la configuration

`docker-compose.yml` lit automatiquement `Backend/.env`. Ce fichier doit déjà
contenir `KEYCLOAK_ADMIN` et `KEYCLOAK_ADMIN_PASSWORD` (voir
`keycloak/.env.example`). Pour publier les images, ajoutez aussi votre identifiant
Docker Hub :

```dotenv
DOCKERHUB_USERNAME=votre-identifiant-dockerhub
```

Les autres variables ont des valeurs de développement par défaut. Vous pouvez
les surcharger dans `.env` : `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`,
`RABBITMQ_USERNAME` et `RABBITMQ_PASSWORD`. Changez ces valeurs avant tout
déploiement partagé ou de production.

## Lancer et vérifier en local

```powershell
cd Backend
docker compose up -d --build
docker compose ps
docker compose logs -f eureka-server menu-service restaurant-service api-gateway
```

Ouvrez Eureka à <http://localhost:8761>. Après le démarrage des services, la
Gateway est disponible sur <http://localhost:8087>, Menu-Service sur
<http://localhost:8085> et Restaurant-Service sur <http://localhost:8082>.
Keycloak est accessible sur <http://localhost:8089>. L'interface RabbitMQ est
sur <http://localhost:15672>.

La Gateway et les microservices s'enregistrent avec
`EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/` et
`EUREKA_INSTANCE_PREFERIPADDRESS=true`. Restaurant-Service reçoit
`DB_HOST=postgres`, le nom de base et ses identifiants ; Menu-Service reçoit
`SPRING_DATA_MONGODB_URI=mongodb://mongodb:27017/MenuDB`. Les deux services
utilisent `RABBITMQ_HOST=rabbitmq`. L'issuer Keycloak reste
`http://localhost:8089/realms/yallafood` pour correspondre aux jetons ; la
récupération des clés JWK depuis les conteneurs passe par
`http://keycloak:8080/realms/yallafood/protocol/openid-connect/certs`.

## Publier sur Docker Hub

Définissez `DOCKERHUB_USERNAME` dans `.env` avec votre compte, puis :

```powershell
docker login
docker compose build
docker compose push eureka-server api-gateway menu-service restaurant-service
```

Les quatre images publiées portent le tag `1.0` :
`<compte>/eureka-server:1.0`, `<compte>/api-gateway:1.0`,
`<compte>/menu-service:1.0` et `<compte>/restaurant-service:1.0`.
La liste explicite de services évite de tenter de publier les images des bases
de données ou des composants tiers.

## Tester sur KillerCoda

Copiez `docker-compose.killer-coda.yml` et le fichier
`keycloak/yallafood-realm.json` sur KillerCoda, en conservant ce dernier dans le
sous-dossier `keycloak`. Le Compose ne contient aucune instruction `build` : il
ne fait que télécharger les images publiées.
Remplacez `yallafood` dans les références d'images par votre identifiant Docker
Hub, ou fournissez `DOCKERHUB_USERNAME` dans l'environnement. Pour un essai
éphémère, Keycloak utilise `admin` / `admin` si aucune variable admin n'est
fournie ; définissez des identifiants appropriés hors d'un environnement de
démonstration.

```bash
docker login
docker compose -f docker-compose.killer-coda.yml up -d
docker ps
```

Dans KillerCoda, ouvrez **Traffic / Ports** et vérifiez le port `8761` pour
afficher Eureka. Les services et leurs dépendances restent sur le même réseau
Compose, même si les ports des bases ne sont pas utilisés depuis le navigateur.

## Diagnostiquer les erreurs courantes

- **Port déjà utilisé** : `docker compose ps` et
  `Get-NetTCPConnection -LocalPort 8761` (ou le port signalé) permettent
  d'identifier le conflit sur Windows. Arrêtez le processus concerné ou changez
  la partie hôte du mapping, par exemple `8762:8761`.
- **Base ou RabbitMQ pas encore prêt** : consultez
  `docker compose ps` puis `docker compose logs postgres mongodb rabbitmq`.
  Les applications attendent l'état `healthy` de leur dépendance ; si elle reste
  en échec, corrigez ses variables, puis relancez
  `docker compose up -d`.
- **Service absent d'Eureka** : vérifiez
  `docker compose logs eureka-server menu-service restaurant-service`, puis
  confirmez que `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE` pointe vers
  `http://eureka-server:8761/eureka/` et que les applications partagent le
  réseau Compose.
- **401 à la Gateway** : une route protégée nécessite un jeton Keycloak valide.
  Vérifiez le realm `yallafood`, l'issuer du jeton
  (`http://localhost:8089/realms/yallafood`) et la disponibilité de Keycloak.
  Un 401 indique une authentification absente/invalide ; un 403 indique un rôle
  insuffisant. Les routes explicitement publiques peuvent répondre sans jeton.
