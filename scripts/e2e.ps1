[CmdletBinding()]
param(
    [switch]$AllowWrites,
    [string]$GatewayUrl,
    [string]$NotificationServiceUrl,
    [string]$RabbitManagementUrl,
    [string]$OrderRequestPath,
    [string]$ModifiedOrderRequestPath,
    [ValidateRange(5, 300)]
    [int]$TimeoutSeconds = 45
)

$ErrorActionPreference = 'Stop'

if (-not $AllowWrites) {
    throw 'Ce test cree et supprime des commandes reelles. Relancez avec -AllowWrites sur un environnement de test.'
}
if (-not $GatewayUrl) { $GatewayUrl = 'http://localhost:8087' }
if (-not $NotificationServiceUrl) { $NotificationServiceUrl = 'http://localhost:8088' }
if (-not $RabbitManagementUrl) { $RabbitManagementUrl = 'http://localhost:15672' }
if (-not $OrderRequestPath) { $OrderRequestPath = $env:E2E_ORDER_REQUEST_FILE }
if (-not $ModifiedOrderRequestPath) { $ModifiedOrderRequestPath = $env:E2E_MODIFIED_ORDER_REQUEST_FILE }

$clientToken = $env:E2E_CLIENT_TOKEN
$restaurantToken = $env:E2E_RESTAURATEUR_TOKEN
$otherRestaurantToken = $env:E2E_AUTRE_RESTAURATEUR_TOKEN
$adminToken = $env:E2E_ADMIN_TOKEN
$courierToken = $env:E2E_LIVREUR_TOKEN
$otherCourierToken = $env:E2E_AUTRE_LIVREUR_TOKEN
$rabbitUser = $env:RABBITMQ_USERNAME
$rabbitPassword = $env:RABBITMQ_PASSWORD

foreach ($required in @(
        @{ Name = 'E2E_CLIENT_TOKEN'; Value = $clientToken },
        @{ Name = 'E2E_RESTAURATEUR_TOKEN'; Value = $restaurantToken },
        @{ Name = 'E2E_AUTRE_RESTAURATEUR_TOKEN'; Value = $otherRestaurantToken },
        @{ Name = 'E2E_ADMIN_TOKEN'; Value = $adminToken },
        @{ Name = 'E2E_LIVREUR_TOKEN'; Value = $courierToken },
        @{ Name = 'E2E_AUTRE_LIVREUR_TOKEN'; Value = $otherCourierToken },
        @{ Name = 'RABBITMQ_USERNAME'; Value = $rabbitUser },
        @{ Name = 'RABBITMQ_PASSWORD'; Value = $rabbitPassword },
        @{ Name = 'E2E_ORDER_REQUEST_FILE'; Value = $OrderRequestPath },
        @{ Name = 'E2E_MODIFIED_ORDER_REQUEST_FILE'; Value = $ModifiedOrderRequestPath }
    )) {
    if (-not $required.Value) { throw "Variable/parametre requis manquant : $($required.Name)." }
}

function Get-TokenSubject([string]$Token) {
    $parts = $Token.Split('.')
    if ($parts.Length -lt 2) { throw 'Un jeton JWT fourni est invalide.' }
    $payload = $parts[1].Replace('-', '+').Replace('_', '/')
    while (($payload.Length % 4) -ne 0) { $payload += '=' }
    $claims = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($payload)) |
        ConvertFrom-Json
    if (-not $claims.sub) { throw 'Un jeton JWT fourni ne contient pas de sub.' }
    return [string]$claims.sub
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Token,
        [object]$Body,
        [hashtable]$ExtraHeaders
    )
    $headers = @{ Authorization = "Bearer $Token" }
    if ($ExtraHeaders) {
        foreach ($name in $ExtraHeaders.Keys) { $headers[$name] = $ExtraHeaders[$name] }
    }
    $uri = $GatewayUrl.TrimEnd('/') + $Path
    try {
        if ($null -eq $Body) {
            $response = Invoke-WebRequest -Method $Method -Uri $uri -Headers $headers `
                -UseBasicParsing -TimeoutSec 20
        } else {
            $json = ConvertTo-Json -InputObject $Body -Depth 30 -Compress
            $response = Invoke-WebRequest -Method $Method -Uri $uri -Headers $headers `
                -ContentType 'application/json' -Body $json -UseBasicParsing -TimeoutSec 20
        }
    } catch {
        $status = 'no-response'
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        throw "HTTP $Method $Path echoue (status $status): $($_.Exception.Message)"
    }
    Write-Host "[HTTP] $($response.StatusCode) $Method $Path"
    if (-not $response.Content) { return $null }
    return $response.Content | ConvertFrom-Json
}

function Assert-ApiStatus {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Token,
        [object]$Body,
        [int]$ExpectedStatus
    )
    $headers = @{ Authorization = "Bearer $Token" }
    $uri = $GatewayUrl.TrimEnd('/') + $Path
    try {
        if ($null -eq $Body) {
            $response = Invoke-WebRequest -Method $Method -Uri $uri -Headers $headers `
                -UseBasicParsing -TimeoutSec 20
        } else {
            $json = ConvertTo-Json -InputObject $Body -Depth 20 -Compress
            $response = Invoke-WebRequest -Method $Method -Uri $uri -Headers $headers `
                -ContentType 'application/json' -Body $json -UseBasicParsing -TimeoutSec 20
        }
        $actualStatus = [int]$response.StatusCode
    } catch {
        if (-not $_.Exception.Response) { throw "Aucune reponse HTTP pour $Method $Path." }
        $actualStatus = [int]$_.Exception.Response.StatusCode
    }
    if ($actualStatus -ne $ExpectedStatus) {
        throw "HTTP $Method ${Path}: attendu $ExpectedStatus, recu $actualStatus."
    }
    Write-Host "[PASS] HTTP $actualStatus $Method $Path"
}

$rabbitAuth = [Convert]::ToBase64String(
    [Text.Encoding]::UTF8.GetBytes("${rabbitUser}:${rabbitPassword}"))
$rabbitHeaders = @{ Authorization = "Basic $rabbitAuth" }
$rabbitVhost = [Uri]::EscapeDataString('/')

function Invoke-RabbitGet([string]$Path) {
    return Invoke-RestMethod -Method Get `
        -Uri ($RabbitManagementUrl.TrimEnd('/') + $Path) `
        -Headers $rabbitHeaders -TimeoutSec 10
}

function Get-RabbitQueue([string]$Name) {
    $queueName = [Uri]::EscapeDataString($Name)
    return Invoke-RabbitGet "/api/queues/$rabbitVhost/$queueName"
}

function Wait-NotificationQueueIdle {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $main = Get-RabbitQueue 'notification.events'
        $retry1 = Get-RabbitQueue 'notification.events.retry.1'
        $retry2 = Get-RabbitQueue 'notification.events.retry.2'
        if (($main.messages -eq 0) -and ($main.messages_unacknowledged -eq 0) `
            -and ($retry1.messages -eq 0) -and ($retry1.messages_unacknowledged -eq 0) `
            -and ($retry2.messages -eq 0) -and ($retry2.messages_unacknowledged -eq 0)) {
            return
        }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)
    throw 'RabbitMQ notification/retry queues did not drain before timeout.'
}

function Get-OrderNotifications {
    param([string]$Role, [string]$UserId, [string]$Token, [string]$OrderId)
    $query = "role=$([Uri]::EscapeDataString($Role))&page=0&size=100"
    if ($UserId) { $query += "&userId=$([Uri]::EscapeDataString($UserId))" }
    $page = Invoke-Api -Method GET -Path "/notifications?$query" -Token $Token
    return @($page.content | Where-Object { [string]$_.orderId -eq $OrderId })
}

function Wait-OrderNotification {
    param(
        [string]$Role,
        [string]$UserId,
        [string]$Token,
        [string]$OrderId,
        [string]$Type,
        [string]$RecipientId
    )
    $matchRecipient = $PSBoundParameters.ContainsKey('RecipientId')
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $records = @(Get-OrderNotifications -Role $Role -UserId $UserId `
            -Token $Token -OrderId $OrderId)
        $record = $records | Where-Object {
            $_.type -eq $Type -and (-not $matchRecipient -or [string]$_.recipientId -eq $RecipientId)
        } | Select-Object -First 1
        if ($record) { return $record }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $deadline)
    throw "Notification $Type introuvable pour la commande $OrderId (role $Role)."
}

function Assert-AdminOrderStatus([string]$OrderId, [string]$ExpectedStatus) {
    $records = @(Get-OrderNotifications -Role 'ADMIN' -Token $adminToken -OrderId $OrderId)
    if ($records.Count -ne 1) {
        throw "Suivi admin non unique pour la commande $OrderId : $($records.Count) ligne(s)."
    }
    if ($records[0].statutCommande -ne $ExpectedStatus) {
        throw "Suivi admin ${OrderId}: attendu $ExpectedStatus, recu $($records[0].statutCommande)."
    }
    Write-Host "[PASS] suivi admin unique #$OrderId -> $ExpectedStatus"
    return $records[0]
}

function New-Order([object]$Request, [string]$Token) {
    $key = [Guid]::NewGuid().ToString()
    return Invoke-Api -Method POST -Path '/commandes' -Token $Token `
        -Body $Request -ExtraHeaders @{ 'Idempotency-Key' = $key }
}

function Set-OrderStatus([string]$OrderId, [string]$Status) {
    return Invoke-Api -Method PUT -Path "/commandes/$OrderId/statut" `
        -Token $restaurantToken -Body @{ statut = $Status }
}

function Publish-DeliveryEvent([string]$OrderId, [string]$Status) {
    $eventId = "e2e-$OrderId-$Status-$([Guid]::NewGuid().ToString('N'))"
    $payload = @{
        orderId = [long]$OrderId
        clientId = $clientSub
        livreurId = $courierSub
        statut = $Status
    } | ConvertTo-Json -Compress
    $publish = @{
        properties = @{
            delivery_mode = 2
            content_type = 'application/json'
            message_id = $eventId
        }
        routing_key = 'livraison.status.changed'
        payload = $payload
        payload_encoding = 'string'
    } | ConvertTo-Json -Depth 10 -Compress
    $uri = $RabbitManagementUrl.TrimEnd('/') +
        "/api/exchanges/$rabbitVhost/yallafood.events/publish"
    $response = Invoke-RestMethod -Method Post -Uri $uri -Headers $rabbitHeaders `
        -ContentType 'application/json' -Body $publish -TimeoutSec 10
    if (-not $response.routed) {
        throw "RabbitMQ n'a pas route l'evenement $Status pour la commande $OrderId."
    }
    Write-Host "[HTTP] RabbitMQ publish $($response.routed) livraison.status.changed ($Status) #$OrderId"
    Wait-NotificationQueueIdle
}

function Read-OrderBody([string]$Path, [string]$ClientId) {
    $fullPath = (Resolve-Path $Path).Path
    $body = Get-Content -LiteralPath $fullPath -Raw | ConvertFrom-Json
    if (-not $body.restaurantId -or -not $body.mode -or -not $body.lignesCommande `
        -or $body.lignesCommande.Count -lt 1) {
        throw "Le JSON $fullPath doit contenir un restaurant, un mode et des lignes reelles."
    }
    $body.clientId = $ClientId
    return $body
}

$clientSub = Get-TokenSubject $clientToken
$restaurantSub = Get-TokenSubject $restaurantToken
$otherRestaurantSub = Get-TokenSubject $otherRestaurantToken
$courierSub = Get-TokenSubject $courierToken
$otherCourierSub = Get-TokenSubject $otherCourierToken
if ($restaurantSub -eq $otherRestaurantSub) {
    throw 'E2E_AUTRE_RESTAURATEUR_TOKEN doit appartenir a un autre restaurateur.'
}
if ($courierSub -eq $otherCourierSub) {
    throw 'E2E_AUTRE_LIVREUR_TOKEN doit appartenir a un autre livreur.'
}
$ownedRestaurants = @(Invoke-Api -Method GET -Path '/restaurants/mine' -Token $restaurantToken)
$ownedRestaurantIds = @($ownedRestaurants | ForEach-Object { [string]$_.id })
$ownerAccountIds = @($ownedRestaurants | ForEach-Object { [string]$_.idRestaurateur } |
    Select-Object -Unique)
$orderBody = Read-OrderBody -Path $OrderRequestPath -ClientId $clientSub
$modifiedBody = Read-OrderBody -Path $ModifiedOrderRequestPath -ClientId $clientSub
if ($ownedRestaurantIds -notcontains [string]$orderBody.restaurantId) {
    throw 'Le jeton restaurateur fourni ne possede pas le restaurant des JSON de test.'
}
if ([string]$orderBody.restaurantId -ne [string]$modifiedBody.restaurantId) {
    throw 'Les JSON de creation et de modification doivent viser le meme restaurant.'
}
if ((ConvertTo-Json $orderBody.lignesCommande -Depth 10 -Compress) -eq
    (ConvertTo-Json $modifiedBody.lignesCommande -Depth 10 -Compress) -and
    $orderBody.adresseLivraison -eq $modifiedBody.adresseLivraison) {
    throw 'Le JSON de modification doit changer une adresse ou une ligne de commande.'
}

$health = Invoke-RestMethod -Method Get `
    -Uri ($NotificationServiceUrl.TrimEnd('/') + '/actuator/health') -TimeoutSec 10
if ($health.status -ne 'UP' -or $health.components.rabbit.status -ne 'UP') {
    throw 'Notification-Service ou son consommateur RabbitMQ n’est pas UP.'
}
$mainQueue = Get-RabbitQueue 'notification.events'
$deadLetterQueue = Get-RabbitQueue 'notification.events.dead-letter'
$retryQueue1 = Get-RabbitQueue 'notification.events.retry.1'
$retryQueue2 = Get-RabbitQueue 'notification.events.retry.2'
if ($mainQueue.consumers -lt 1) { throw 'La queue notification.events n’a aucun consommateur.' }
if ($mainQueue.messages -ne 0 -or $mainQueue.messages_unacknowledged -ne 0 `
    -or $retryQueue1.messages -ne 0 -or $retryQueue1.messages_unacknowledged -ne 0 `
    -or $retryQueue2.messages -ne 0 -or $retryQueue2.messages_unacknowledged -ne 0 `
    -or $deadLetterQueue.messages -ne 0 -or $deadLetterQueue.messages_unacknowledged -ne 0) {
    throw 'Les queues RabbitMQ doivent etre drainees et la DLQ vide avant le test.'
}
$initialDeadLetters = [int]$deadLetterQueue.messages
Write-Host '[PASS] Notification-Service UP, consommateur actif, queues initialement vides.'

try {
    $created = New-Order -Request $orderBody -Token $clientToken
    $orderId = [string]$created.id
    if (-not $orderId -or $created.statut -ne 'EN_ATTENTE') {
        throw 'POST /commandes n’a pas cree une commande en attente.'
    }
    Write-Host "[PASS] client a cree la commande #$orderId"
    Wait-NotificationQueueIdle

    $clientOrders = Invoke-Api -Method GET -Path "/commandes/client/$clientSub" -Token $clientToken
    if (-not (@($clientOrders) | Where-Object { [string]$_.id -eq $orderId })) {
        throw "La commande #$orderId n'apparait pas dans la liste du client."
    }
    $restaurantNotice = Wait-OrderNotification -Role RESTAURATEUR -UserId $restaurantSub `
        -Token $restaurantToken -OrderId $orderId -Type NOUVELLE_COMMANDE
    if ($ownerAccountIds -notcontains [string]$restaurantNotice.recipientId) {
        throw 'La notification restaurateur ne cible pas un compte proprietaire des restaurants du jeton.'
    }
    Write-Host "[PASS] notification NOUVELLE_COMMANDE visible au restaurateur proprietaire #$orderId"
    $adminTracking = Assert-AdminOrderStatus -OrderId $orderId -ExpectedStatus EN_ATTENTE
    Assert-ApiStatus -Method POST -Path '/notifications' -Token $adminToken `
        -Body @{} -ExpectedStatus 404
    Assert-ApiStatus -Method PATCH -Path "/notifications/$($adminTracking.id)/lue" `
        -Token $adminToken -Body @{} -ExpectedStatus 403

    $updated = Invoke-Api -Method PUT -Path "/commandes/$orderId" `
        -Token $clientToken -Body $modifiedBody
    if ([string]$updated.id -ne $orderId `
        -or $updated.adresseLivraison -ne $modifiedBody.adresseLivraison) {
        throw "PUT /commandes/$orderId n'a pas applique la modification fournie."
    }
    Write-Host "[PASS] client a modifie la commande #$orderId"

    foreach ($status in @('ACCEPTEE', 'EN_PREPARATION', 'PRETE')) {
        $changed = Set-OrderStatus -OrderId $orderId -Status $status
        if ($changed.statut -ne $status) { throw "Transition vers $status non confirmee." }
        Wait-NotificationQueueIdle
        switch ($status) {
            'ACCEPTEE' {
                Wait-OrderNotification -Role CLIENT -UserId $clientSub -Token $clientToken `
                    -OrderId $orderId -Type COMMANDE_ACCEPTEE | Out-Null
            }
            'EN_PREPARATION' {
                Wait-OrderNotification -Role CLIENT -UserId $clientSub -Token $clientToken `
                    -OrderId $orderId -Type EN_PREPARATION | Out-Null
            }
            'PRETE' {
                Wait-OrderNotification -Role LIVREUR -UserId $courierSub -Token $courierToken `
                    -OrderId $orderId -Type A_LIVRER | Out-Null
            }
        }
        $expectedAdminStatus = if ($status -eq 'PRETE') { 'PRETE' } else { $status }
        Assert-AdminOrderStatus -OrderId $orderId -ExpectedStatus $expectedAdminStatus
        Write-Host "[PASS] statut $status et notification associee #$orderId"
    }

    foreach ($deliveryStatus in @('LIVREUR_ASSIGNE', 'EN_LIVRAISON', 'LIVREUR_ARRIVE', 'LIVREE')) {
        Publish-DeliveryEvent -OrderId $orderId -Status $deliveryStatus
        if ($deliveryStatus -eq 'LIVREUR_ASSIGNE') {
            Wait-OrderNotification -Role LIVREUR -UserId $courierSub -Token $courierToken `
                -OrderId $orderId -Type LIVREUR_ASSIGNE -RecipientId $courierSub | Out-Null
        } else {
            Wait-OrderNotification -Role CLIENT -UserId $clientSub -Token $clientToken `
                -OrderId $orderId -Type $deliveryStatus | Out-Null
        }
        $adminStatus = if ($deliveryStatus -eq 'LIVREE') { 'LIVREE' } else { 'EN_LIVRAISON' }
        Assert-AdminOrderStatus -OrderId $orderId -ExpectedStatus $adminStatus
        Write-Host "[PASS] evenement livraison $deliveryStatus consomme pour #$orderId"
    }

    $otherRestaurantRows = @(Get-OrderNotifications -Role RESTAURATEUR `
        -UserId $otherRestaurantSub -Token $otherRestaurantToken -OrderId $orderId)
    if ($otherRestaurantRows.Count -ne 0) {
        throw 'Un autre restaurateur voit la notification de la commande.'
    }
    Write-Host '[PASS] un autre restaurateur ne voit pas la notification.'
    $otherCourierRows = @(Get-OrderNotifications -Role LIVREUR -UserId $otherCourierSub `
        -Token $otherCourierToken -OrderId $orderId |
        Where-Object { $_.type -eq 'LIVREUR_ASSIGNE' })
    if ($otherCourierRows.Count -ne 0) {
        throw 'Un autre livreur voit la notification ciblee.'
    }
    Write-Host '[PASS] un autre livreur ne voit pas la notification ciblee.'

    $deleteClientOrder = New-Order -Request $orderBody -Token $clientToken
    $deleteClientOrderId = [string]$deleteClientOrder.id
    Wait-NotificationQueueIdle
    Invoke-Api -Method DELETE -Path "/commandes/$deleteClientOrderId" `
        -Token $clientToken | Out-Null
    Wait-NotificationQueueIdle
    foreach ($role in @('CLIENT', 'RESTAURATEUR', 'ADMIN')) {
        $token = switch ($role) {
            'CLIENT' { $clientToken }
            'RESTAURATEUR' { $restaurantToken }
            'ADMIN' { $adminToken }
        }
        $userId = switch ($role) {
            'CLIENT' { $clientSub }
            'RESTAURATEUR' { $restaurantSub }
            default { $null }
        }
        $remaining = @(Get-OrderNotifications -Role $role -UserId $userId `
            -Token $token -OrderId $deleteClientOrderId)
        if ($remaining.Count -ne 0) {
            throw "La suppression de #$deleteClientOrderId n'a pas nettoye les notifications $role."
        }
    }
    Write-Host "[PASS] suppression client #$deleteClientOrderId et nettoyage notifications"

    $adminCreated = New-Order -Request $orderBody -Token $adminToken
    $adminOrderId = [string]$adminCreated.id
    Wait-NotificationQueueIdle
    Assert-AdminOrderStatus -OrderId $adminOrderId -ExpectedStatus EN_ATTENTE | Out-Null
    $adminUpdated = Invoke-Api -Method PUT -Path "/commandes/$adminOrderId" `
        -Token $adminToken -Body $modifiedBody
    if ([string]$adminUpdated.id -ne $adminOrderId `
        -or $adminUpdated.adresseLivraison -ne $modifiedBody.adresseLivraison) {
        throw "PUT admin /commandes/$adminOrderId n'a pas applique la modification."
    }
    Wait-NotificationQueueIdle
    $adminOrders = Invoke-Api -Method GET -Path '/commandes' -Token $adminToken
    if (-not (@($adminOrders) | Where-Object { [string]$_.id -eq $adminOrderId })) {
        throw "La commande admin #$adminOrderId n'apparait pas dans la liste."
    }
    $adminOrder = Invoke-Api -Method GET -Path "/commandes/$adminOrderId" -Token $adminToken
    if ([string]$adminOrder.id -ne $adminOrderId) { throw "Commande admin #$adminOrderId introuvable." }
    Invoke-Api -Method DELETE -Path "/commandes/$adminOrderId" -Token $adminToken | Out-Null
    Wait-NotificationQueueIdle
    $deletedAdminRows = @(Get-OrderNotifications -Role ADMIN -Token $adminToken -OrderId $adminOrderId)
    if ($deletedAdminRows.Count -ne 0) { throw "Les notifications de #$adminOrderId n'ont pas ete nettoyees." }
    Write-Host "[PASS] creation, modification, consultation et suppression admin #$adminOrderId"

    $finalQueue = Get-RabbitQueue 'notification.events'
    $finalRetry1 = Get-RabbitQueue 'notification.events.retry.1'
    $finalRetry2 = Get-RabbitQueue 'notification.events.retry.2'
    $finalDeadLetters = Get-RabbitQueue 'notification.events.dead-letter'
    if ($finalQueue.messages -ne 0 -or $finalQueue.messages_unacknowledged -ne 0 `
        -or $finalRetry1.messages -ne 0 -or $finalRetry1.messages_unacknowledged -ne 0 `
        -or $finalRetry2.messages -ne 0 -or $finalRetry2.messages_unacknowledged -ne 0 `
        -or $finalDeadLetters.messages -ne $initialDeadLetters `
        -or $finalDeadLetters.messages_unacknowledged -ne 0) {
        throw 'Une notification reste en attente/non acquittee ou a ete envoyee en DLQ.'
    }
    Write-Host '[PASS] queue notification.events vide, aucun message non acquitte, DLQ inchangee.'
    Write-Host "[INFO] Commande #$orderId terminee et conservee pour inspection."
} catch {
    Write-Error $_
    Write-Host '[FAIL] E2E interrompu. Les commandes de test creees avant l erreur peuvent rester en base.'
    exit 1
}
