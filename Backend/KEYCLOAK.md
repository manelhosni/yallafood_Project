# Configuration Keycloak YallaFood

Cette configuration suit les deux ateliers : Keycloak émet des JWT, la Gateway et les microservices les valident, puis chaque API applique les rôles YallaFood. Le navigateur utilise Authorization Code avec PKCE ; aucun secret client n'est embarqué dans Angular.

## 1. Démarrer Keycloak

Dans `Backend`, copier `keycloak/.env.example` vers `.env`, remplacer les valeurs par un nom et un mot de passe admin locaux, puis lancer :

```powershell
docker compose --env-file .env -f docker-compose.keycloak.yml up -d
```

Ouvrir `http://localhost:8089`, se connecter avec les identifiants de `.env`, puis choisir le realm `yallafood`. Le realm, les rôles et les clients `yallafood-frontend`, `gateway` et `yallafood-dashboard` sont importés au premier démarrage.

Dans **Clients > yallafood-dashboard > Credentials**, copier le secret généré et le définir dans l'environnement du processus Admin-Dashboard sous `KEYCLOAK_DASHBOARD_CLIENT_SECRET`. Ce client confidentiel sert uniquement au tableau de bord serveur sur le port 8090.

## 2. Créer les comptes et attribuer les rôles

Dans **Users**, créer les comptes nécessaires, définir un mot de passe non temporaire dans **Credentials**, puis attribuer dans **Role mapping > Assign role > Filter by realm roles** le rôle correspondant :

| Acteur du diagramme | Rôle Keycloak |
| --- | --- |
| Client | `CLIENT` |
| Restaurateur | `RESTAURATEUR` |
| Livreur | `LIVREUR` |
| Administrateur | `ADMIN` |

L'inscription publique et l'attribution de rôles par l'utilisateur sont désactivées. Les comptes et leurs rôles sont créés par un administrateur pour éviter qu'un visiteur puisse s'attribuer le rôle `ADMIN`.

## 3. Lancer l'application

Démarrer Eureka, les microservices, puis l'API Gateway sur leurs ports habituels. Démarrer le frontend depuis `Frontend` avec `npm start`. Angular redirige l'utilisateur vers Keycloak pour la connexion ; les appels à `http://localhost:8087` transmettent le jeton d'accès. Le tableau de bord serveur (port 8090) redirige aussi vers Keycloak et est réservé au rôle `ADMIN`.

L'issuer par défaut est `http://localhost:8089/realms/yallafood`. Pour un autre environnement, définir `KEYCLOAK_ISSUER_URI` et `KEYCLOAK_JWK_SET_URI` sur la Gateway et chaque microservice. Les identifiants admin Keycloak ne sont nécessaires qu'au conteneur Keycloak.

## 4. Vérifier les autorisations

- Sans jeton, `GET http://localhost:8087/restaurants` et `GET http://localhost:8087/menus` sont publics ; une opération protégée renvoie `401`.
- Avec un jeton client (`CLIENT`), les opérations de commande sont autorisées, tandis qu'une mutation de restaurant renvoie `403`.
- Avec un jeton restaurateur (`RESTAURATEUR`), les mutations de restaurant et de menu sont autorisées ; l'administration des restaurateurs reste réservée à `ADMIN`.
- Les routes de livraison sont limitées aux acteurs concernés ; `/livreurs/**` et `/restaurateurs/**` sont réservées à `ADMIN`.
- `/actuator/health`, `/actuator/info` et les spécifications OpenAPI restent accessibles sans jeton pour le diagnostic.

Dans Postman, choisir **Authorization > OAuth 2.0 > Authorization Code (With PKCE)**, utiliser le client public `yallafood-frontend`, l'URL de découverte `http://localhost:8089/realms/yallafood/.well-known/openid-configuration`, le callback fourni par Postman et le challenge PKCE `S256`. Ne pas utiliser Client Credentials pour simuler un utilisateur : ce flux représente une application, pas un client, un restaurateur ou un livreur.

Pour les appels du tableau de bord Admin, définir également `KEYCLOAK_DASHBOARD_CLIENT_SECRET` avec le secret récupéré dans le client `yallafood-dashboard` avant de démarrer l'application. Les URL `KEYCLOAK_ISSUER_URI` et `KEYCLOAK_JWK_SET_URI` doivent désigner le même realm.
