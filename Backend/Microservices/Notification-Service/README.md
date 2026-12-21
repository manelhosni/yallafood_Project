# Notification-Service (Node.js)

The service runs on port `8088`, stores data in MySQL database `notification_db`, and validates Keycloak access tokens using the realm's JWKS endpoint. Copy `.env.example` to `.env` only if a service-local `.env` does not already exist, then set the MySQL, RabbitMQ, Eureka, and SMTP values for the target environment.

## Run locally

```powershell
Push-Location Backend\Microservices\Notification-Service
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
npm.cmd ci
npm.cmd test
npm.cmd start
Pop-Location
```

Set the placeholder credentials and trusted CA path in `.env` before startup. The example requires verified MySQL TLS (`DB_SSL=true`); for a private/self-signed server certificate, `DB_SSL_CA` must point to its trusted CA file. Keep verification enabled. A local MySQL account configured for `mysql_native_password` may use `DB_SSL=false` if TLS is unavailable. MySQL must be reachable before startup. The configured bootstrap account needs `CREATE DATABASE` permission when `DB_CREATE_DATABASE=true`; `DB_USER` needs privileges to create and modify tables in `DB_NAME`. Startup applies versioned SQL migrations and fails clearly if the database is unavailable. The legacy H2 file in `data/` is not read or deleted; moving its records to MySQL requires a separate, backed-up export/import.

## HTTP API

All `/notifications` routes require a Keycloak bearer token with one of `CLIENT`, `RESTAURATEUR`, `LIVREUR`, or `ADMIN` in `realm_access.roles`. For clients and couriers, `recipientId` is the authenticated JWT `sub`. For restaurateurs, it is the Restaurant-Service `idRestaurateur`; reads and mutations verify the caller's `sub` and resolve their owned account IDs through the authenticated `/restaurants/mine` endpoint. Admins can list only `ADMIN` order-tracking notifications; those rows cannot be manually created or mutated.

| Method | Route | Description |
|---|---|---|
| GET | `/notifications?role=&userId=&page=0&size=20` | Paginated list, scoped to the authenticated user; admins use `role=ADMIN` |
| PATCH | `/notifications/lire-tout` | Mark the current user's notifications as read |
| PATCH | `/notifications/:id/lue` | Mark an owned notification as read |
| DELETE | `/notifications/:id` | Delete |
| GET | `/actuator/health` | Health |
| GET | `/v3/api-docs` | Gateway/OpenAPI compatibility |

There is no HTTP creation or content-update route. Notifications are generated from order lifecycle events.

## Messaging and delivery

When `RABBITMQ_ENABLED=true`, the consumer binds the existing durable `notification.events` queue to `yallafood.events` with `#`. It handles `commande.created`, `commande.validated`, `commande.status.changed` and the JSON `livraison.status.changed` contract documented in `docs/CONTRAT-EVENEMENTS.md`. The current `livraison.requested` text event has no delivery status or courier subject, so it is acknowledged and ignored. Restaurant-owner IDs are resolved from Restaurant-Service; set `RESTAURANT_SERVICE_URL` to its base URL. Stable message IDs suppress duplicate events. Retries use TTL queues and then the existing dead-letter exchange/queue.

`PRETE` currently creates a shared, unassigned courier notice: Livraison-Service has no courier-assignment model or event carrying a courier ID. The shared notice is visible to authenticated couriers, but cannot be marked read or deleted as if it belonged to one courier. Per-courier delivery notifications require an assignment source first.

Email delivery uses SMTP settings and a MySQL outbox with retry attempts and a history endpoint. A recipient is taken only from the verified JWT email claim. No email is sent when the claim or SMTP configuration is absent. `SmsProvider` is an adapter seam only; no SMS provider is configured. Stop the old Java Notification-Service before enabling the Node Rabbit consumer to prevent both implementations competing for `notification.events`.

The service can register `NOTIFICATION-SERVICE` with Eureka using its REST API when `EUREKA_ENABLED=true`; this is a Node-side registration implementation, not a pre-existing Node Eureka client. Set a reachable `EUREKA_INSTANCE_HOSTNAME`/`EUREKA_INSTANCE_IP` when running in a container so Gateway and Feign clients can reach port 8088.
