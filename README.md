# yallafood_Project
Une plateforme numérique qui facilite la découverte des restaurants, la consultation des menus et la commande de repas à emporter ou en livraison.

## Tester le Load Balancing et le Circuit Breaker de COMMANDE-SERVICE

La Gateway écoute sur `8087`. Les deux instances de Commande-Service écoutent sur `8081` et `8083`, s'enregistrent dans Eureka sous `COMMANDE-SERVICE` et sont choisies alternativement. La réponse de `/commandes/test` affiche le port de l'instance sélectionnée.

Avant de démarrer, arrêter les anciennes exécutions sur les ports `8081`, `8083` et `8087`. Depuis la racine du dépôt, ouvrir quatre terminaux PowerShell et lancer dans cet ordre :

```powershell
mvn -f Backend\Eureka-Server\pom.xml spring-boot:run
```

```powershell
mvn -f Backend\API-Gateway\pom.xml spring-boot:run
```

```powershell
mvn -f Backend\Microservices\Commande-Service\pom.xml spring-boot:run
```

```powershell
mvn -f Backend\Microservices\Commande-Service\pom.xml spring-boot:run "-Dspring-boot.run.arguments=--server.port=8083"
```

Dans Eureka (`http://localhost:8761`), vérifier qu'il n'y a que deux lignes `COMMANDE-SERVICE`, sur `8081` et `8083`. Puis actualiser plusieurs fois `http://localhost:8087/commandes/test` : les réponses doivent alterner `8081`, `8083`, `8081`, `8083`.

### Tester et observer le Circuit Breaker

La configuration ouvre le circuit après au moins 3 appels et un taux d'échec de 50 % sur une fenêtre de 5 appels. Il reste ouvert 10 secondes, puis passe automatiquement à `HALF_OPEN` et autorise 3 appels de test.

Après avoir appelé `/commandes/test` une fois avec les services actifs, observer l'état initial :

```powershell
curl.exe http://localhost:8087/actuator/circuitbreakers
curl.exe http://localhost:8087/actuator/circuitbreakerevents
curl.exe http://localhost:8087/actuator/health
curl.exe "http://localhost:8087/actuator/metrics/resilience4j.circuitbreaker.state?tag=name:commandeCircuitBreaker&tag=state:closed"
```

`/actuator/health` donne l'état textuel du circuit ; la métrique `state:closed` vaut `1` en état `CLOSED`.

Arrêter les deux processus Commande-Service avec `Ctrl+C`, puis envoyer trois requêtes via la Gateway :

```powershell
curl.exe -i http://localhost:8087/commandes/test
curl.exe -i http://localhost:8087/commandes/test
curl.exe -i http://localhost:8087/commandes/test
curl.exe http://localhost:8087/actuator/health
curl.exe "http://localhost:8087/actuator/metrics/resilience4j.circuitbreaker.state?tag=name:commandeCircuitBreaker&tag=state:open"
```

Les requêtes reçoivent le fallback existant en HTTP 503 avec `service: COMMANDE-SERVICE`. Le circuit passe à `OPEN` et la métrique `state:open` vaut `1`.

Après 10 secondes, vérifier `HALF_OPEN` sans relancer Commande-Service :

```powershell
curl.exe http://localhost:8087/actuator/health
curl.exe "http://localhost:8087/actuator/metrics/resilience4j.circuitbreaker.state?tag=name:commandeCircuitBreaker&tag=state:half_open"
```

La métrique `state:half_open` vaut `1`. Jusqu'à 3 appels de test sont permis. Des échecs rouvrent le circuit ; des appels réussis après redémarrage d'une instance le referment.
