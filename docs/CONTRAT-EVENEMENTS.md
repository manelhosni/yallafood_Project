# Contrat d’evenements Livraison → Notification

## Evenement attendu

- **Nom :** `DeliveryLifecycleEvent`
- **Exchange :** `yallafood.events` (topic durable existant)
- **Routing key :** `livraison.status.changed`
- **Format :** JSON UTF-8 de 2 000 octets maximum ; `messageId` AMQP stable et unique obligatoire.
- **Champs :** `orderId` (entier ou chaine numerique), `clientId` (sub Keycloak, requis pour adresser le client), `statut` (`LIVREUR_ASSIGNE`, `EN_LIVRAISON`, `LIVREUR_ARRIVE` ou `LIVREE`), `livreurId` (sub Keycloak ; requis pour `LIVREUR_ASSIGNE`, facultatif sinon), `message` (facultatif).

Exemple :

```json
{
  "orderId": 42,
  "clientId": "client-keycloak-sub",
  "livreurId": "courier-keycloak-sub",
  "statut": "LIVREUR_ASSIGNE"
}
```

`LIVREUR_ASSIGNE` produit une notification ciblée au livreur si son `livreurId` est fourni. `EN_LIVRAISON`, `LIVREUR_ARRIVE` et `LIVREE` notifient le client ; chaque événement cible aussi le livreur quand `livreurId` est présent. Chaque événement fait un upsert de l’unique notification admin de la commande. Pour l’affichage du cycle de commande, `LIVREUR_ASSIGNE`, `EN_LIVRAISON` et `LIVREUR_ARRIVE` mettent le suivi admin à `EN_LIVRAISON`, puis `LIVREE` à `LIVREE`.

## Format actuellement publié par Livraison-Service

Le code présent publie déjà `livraison.requested` sur `yallafood.events`. Le corps est du texte (`Livraison demandée après validation : ` suivi du texte de `commande.validated`, avec notamment `commandeId`, `clientId`, `restaurantId`, `COMMANDE_STATUT=ACCEPTEE` et `platIds`). Il ne contient pas `livreurId` et ne représente aucun des quatre statuts de livraison ci-dessus. Notification-Service l’ignore et l’acquitte : cet événement de demande ne déclenche donc pas de notification de livraison.

**Écarts à convenir avec l’équipe Livraison :** routing key `livraison.requested` au lieu de `livraison.status.changed`, texte au lieu de JSON, `commandeId` au lieu de `orderId`, absence de `livreurId` et de statuts de progression. Le contrat attendu n’exige aucune modification de Livraison-Service dans ce dépôt. Tant qu’un événement de progression n’est pas publié, la partie commande et ses notifications reste indépendante ; les notifications de livraison ne sont créées qu’à la réception de l’événement correspondant.

Le script `scripts/e2e.ps1` utilise des jetons et deux corps de commande fournis par l’équipe depuis des données réelles ; il publie lui-même les événements de livraison via l’API de management RabbitMQ. Il requiert `-AllowWrites` et laisse la commande terminée pour inspection. Définir `E2E_CLIENT_TOKEN`, `E2E_RESTAURATEUR_TOKEN`, `E2E_AUTRE_RESTAURATEUR_TOKEN`, `E2E_ADMIN_TOKEN`, `E2E_LIVREUR_TOKEN`, `E2E_AUTRE_LIVREUR_TOKEN`, `E2E_ORDER_REQUEST_FILE`, `E2E_MODIFIED_ORDER_REQUEST_FILE`, `RABBITMQ_USERNAME` et `RABBITMQ_PASSWORD`, puis exécuter depuis la racine `.\scripts\e2e.ps1 -AllowWrites`. Les jetons alternatifs doivent appartenir à des comptes distincts. Les JSON doivent contenir une commande valide basée sur un restaurant et des plats existants.
