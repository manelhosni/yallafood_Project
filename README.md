# yallafood_Project
Une plateforme numérique qui facilite la découverte des restaurants, la consultation des menus et la commande de repas à emporter ou en livraison.

## Tester le Load Balancing et le Circuit Breaker 

le membres de l'équipe : 
Manel Hosni 
Maryem Bdira filali 
Doua ben rejab 
Mahdi ben fattoum

## Communication synchrone entre microservices

Les appels interservices utilisent OpenFeign et les noms Eureka; aucune adresse IP ni aucun port de service n'est code en dur dans les clients Feign.

Demarrer Eureka sur le port 8761, puis Restaurant-Service, Menu-Service, Notification-Service, Commande-Service et Livraison-Service. Attendre leur enregistrement dans Eureka avant d'appeler les routes.

- `GET http://localhost:8087/menus/1` recupere le menu et demande son restaurant a Restaurant-Service.
- `GET http://localhost:8087/commandes/validation?restaurantId=1&menuId=1` demande le restaurant et le menu a leurs services pour verifier qu'ils sont associes.
- `POST http://localhost:8087/commandes/validation/notification` valide les references puis envoie une notification. Corps JSON : `{"restaurantId":1,"menuId":1}`.
- `GET http://localhost:8087/livraisons/validation-commande?restaurantId=1&menuId=1` demande la validation a Commande-Service.
- `POST http://localhost:8087/livraisons/validation-commande/notification` valide la commande puis envoie une notification. Corps JSON : `{"restaurantId":1,"menuId":1}`.

Les validations de commande/livraison ci-dessus restent des appels de validation et ne creent pas d'enregistrement. Notification-Service persiste les notifications dans MySQL et les expose via la Gateway; l'état lu/non lu est conservé côté serveur.

## Gestion des commandes

Commande-Service expose aussi des commandes persistées dans sa base H2 en mémoire :

- `POST /commandes` cree une commande; `GET /commandes/{id}` et `GET /commandes/client/{clientId}` la consultent.
- Le frontend envoie `Idempotency-Key` (UUID) pour éviter une seconde création lors d'une nouvelle tentative réseau; Commande-Service conserve cette clé avec une contrainte unique.
- `GET /commandes` est reserve a `ADMIN`; `GET /commandes/restaurateur` retourne uniquement les commandes des restaurants associés à l'e-mail Keycloak du restaurateur.
- `PUT /commandes/{id}` modifie une commande encore en attente; `DELETE /commandes/{id}` la supprime uniquement dans cet etat.
- `PUT /commandes/{id}/statut` applique une transition autorisee et vérifie l'appartenance du restaurant pour le rôle `RESTAURATEUR`. Statuts : `EN_ATTENTE`, `CONFIRMEE`, `REFUSEE`, `EN_PREPARATION`, `PRETE`, `EN_LIVRAISON`, `LIVREE`, `ANNULEE`.
- La création vérifie l'ouverture du restaurant, l'existence et la disponibilité des plats, ainsi que l'activité du menu. Les prix et le total sont calculés par Commande-Service; les frais de livraison sont fixés à 3 TND (0 TND pour `A_EMPORTER`), indépendamment de la valeur envoyée par le client.
- `GET /restaurants/mine` est réservé au restaurateur connecté et sert à vérifier la propriété des commandes.

Exemple de création via la Gateway (le token `CLIENT` doit avoir `clientId` égal à son sujet Keycloak) :

```json
{
  "clientId": "<sujet-Keycloak>",
  "restaurantId": 1,
  "mode": "LIVRAISON",
  "adresseLivraison": "10 rue de Tunis",
  "fraisLivraison": 3.50,
  "lignesCommande": [
    { "platId": "<id-string-du-plat>", "quantite": 2 }
  ]
}
```

Les prix des plats sont relus depuis Menu-Service et `montantTotal` est calcule par Commande-Service. Les identifiants de plats et de menus sont des chaînes MongoDB. La console H2 locale est disponible sur `http://localhost:8081/h2-console` avec JDBC URL `jdbc:h2:mem:commande-db`, utilisateur `sa` et mot de passe vide. Cette base étant en mémoire par défaut, ses données disparaissent au redémarrage du service.

Notification-Service prend en charge `GET /notifications/user/:userId`, `GET /notifications/user/:userId/unread/count`, `PUT /notifications/:id/read` et `PUT /notifications/read-all`. Il consomme les événements RabbitMQ `commande.created`, `commande.validated`, `commande.status.changed` et `livraison.requested`; les événements de commande routent vers le sujet Keycloak du client.

## Documentation Swagger / OpenAPI

Demarrer les microservices et l'API Gateway, puis ouvrir `http://localhost:8087/swagger-ui.html`. La liste Swagger permet de choisir les specifications Restaurant, Menu, Commande, Livraison et Notification. Les specifications sont proxifiees par la Gateway via Eureka. Chaque service expose aussi son interface locale sur `/swagger-ui.html` et son document OpenAPI sur `/v3/api-docs`.

## Communication asynchrone avec RabbitMQ

Les services publient et consomment des messages texte sur l'exchange topic durable `yallafood.events`. Les files durables sont `menu.restaurant.events`, `commande.restaurant.events`, `livraison.commande.events` et `notification.events`. Les événements publiés utilisent les clés `restaurant.created`, `restaurant.updated`, `restaurant.deleted`, `menu.viewed`, `commande.created`, `commande.validated`, `commande.status.changed` et `livraison.requested`.

Demarrer RabbitMQ avant les microservices, puis attendre que les consommateurs Menu, Commande, Livraison et Notification aient démarré et déclaré leurs files avant de publier des événements. Par défaut, les propriétés utilisent `localhost:5672` avec `guest/guest`; elles peuvent être remplacées par `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME` et `RABBITMQ_PASSWORD`. Le tableau d'administration est disponible sur `http://localhost:15672` si le plugin RabbitMQ Management est activé.

Exemples pour observer le flux :

- Créer, modifier ou supprimer un restaurant via `POST/PUT/DELETE /restaurants` publie un événement reçu par Menu-Service, Commande-Service et Notification-Service.
- `GET /menus/1` publie `menu.viewed`, reçu par Notification-Service.
- Dans Swagger, `POST /commandes/validation/async` avec `{"restaurantId":1,"menuId":1}` valide les références via les appels synchrones existants, puis publie `commande.validated`. Livraison-Service reçoit l'événement et publie à son tour `livraison.requested`, consommé par Notification-Service.
- Les consommateurs affichent les messages dans leurs logs; les files d'attente et les compteurs Ready/Unacked sont observables dans RabbitMQ Management.

L'API répond `202 Accepted` à la publication de validation, sans attendre les consommateurs. Les messages de cycle de vie des commandes sont publiés après commit. Publication RabbitMQ et écriture H2 ne forment pas une transaction atomique (pas d'outbox dans cette version).

## Images des plats

Depuis le tableau d'administration, une image JPEG, PNG ou WebP de 5 Mo maximum peut être choisie depuis l'ordinateur lors de l'ajout ou de la modification d'un plat. Les fichiers sont stockés dans MongoDB GridFS et servis par Menu-Service, pas dans un dossier local du poste. Pour retrouver les mêmes images sur un autre ordinateur, connectez le projet à la même base MongoDB ou migrez la base `MenuDB` avec ses collections GridFS.
