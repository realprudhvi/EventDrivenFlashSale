# Event-driven flash sale

A Spring Boot microservices demo for a flash sale. Product `1` starts with ten units on a fresh database. A purchase reserves one unit and returns a receipt. Two independent Kafka consumers print the order ID so you can follow a purchase across all three services.

```mermaid
flowchart LR
    Client -->|HTTP| API[mysql-service]
    API -->|stock and orders| DB[(MySQL)]
    API -->|receipt cache| Cache[(Redis)]
    API -->|after commit| Topic[Kafka / order-placed]
    Topic --> Order[order-service]
    Topic --> Notify[notification-service]
    Notify -->|failed messages| DLT[Kafka / order-placed.DLT]
```

| Spring Boot service | Responsibility | Kafka consumer group |
| --- | --- | --- |
| [mysql-service](mysql-service) | Hosts the REST API on port 8080, owns the MySQL schema, caches receipts and publishes order IDs | Producer only |
| [order-service](order-service) | Prints each order event to its console | `order-log` |
| [notification-service](notification-service) | Validates the order ID and prints a simulated notification | `notifications` |

Each Maven module starts as a separate Java process. The consumers use different groups so both receive the same event. Only the API connects to MySQL and Redis. Neither consumer needs an HTTP port.

## Compile without Docker

Use JDK 27 and set `JAVA_HOME` to its installation directory. From the repository root, compile all three services and the test sources without starting any services or running tests.

```powershell
.\mvnw.cmd test-compile
```

## Run the local demo

The demo uses HTTP Basic and hardcoded local credentials. Keep it on a trusted development machine.

Start the infrastructure with Docker Compose and wait for MySQL, Kafka and Redis to be ready. Then start the API.

```powershell
docker compose up -d
.\mvnw.cmd -pl mysql-service spring-boot:run
```

Once the API has started, run each consumer in its own terminal from the repository root.

```powershell
.\mvnw.cmd -pl order-service spring-boot:run
```

```powershell
.\mvnw.cmd -pl notification-service spring-boot:run
```

### Place an order

In another PowerShell terminal, check stock and try to buy as the viewer. The read succeeds and the purchase returns `403`.

```powershell
curl.exe -u viewer:demo http://localhost:8080/stock/1
curl.exe -i -u viewer:demo -X POST http://localhost:8080/orders/1
```

Buy as the customer. Copy the `id` from the `201` response into the receipt URL.

```powershell
curl.exe -i -u customer:demo -H "Idempotency-Key: purchase-001" -X POST http://localhost:8080/orders/1
curl.exe -u customer:demo "http://localhost:8080/orders/<order-id>"
curl.exe -u viewer:demo http://localhost:8080/stock/1
```

For a new purchase, look for the same receipt ID in the two consumer terminals. Example output follows.

```text
Order Service: order event received 7596ff5c-edfa-4f80-90f8-c1b2bf42cc3d
Notification Service: order event received 7596ff5c-edfa-4f80-90f8-c1b2bf42cc3d
```

Repeat the customer POST with the same key. The API returns the original receipt without decrementing stock or publishing another event. Use a fresh key for a new purchase.

## Design and limits

- **Role-based access control (RBAC).** Spring Security lets both demo users read stock. Only the customer can place orders and read their own receipts.
- **Idempotency.** A MySQL primary key on `(customer, request_key)` serializes concurrent retries. Each key must contain 1–128 visible ASCII characters. A rollback releases the key. Reusing a successful key for another product returns `409`.
- **Optimistic concurrency control.** The stock update checks the previously read quantity and requires positive stock. A concurrent change or sellout returns `409`. The key claim, stock decrement and receipt insert share one transaction. Flyway applies the [schema migrations](mysql-service/src/main/resources/db/migration).
- **Caching.** Redis stores receipts for five minutes, keyed by order ID and customer. Stock reads always go to MySQL.
- **Kafka delivery.** After commit, the API sends the order UUID as both key and value on `order-placed`. A crash or send failure can leave a committed order without an event. Kafka redelivery can produce duplicate console messages.
- **Dead letters.** If the notification consumer cannot parse the UUID, it retries twice at one-second intervals before forwarding the failed record to `order-placed.DLT`. Notifications are console messages only.

## Tests and shutdown

With the infrastructure running, `.\mvnw.cmd -pl mysql-service test` runs the context and concurrent retry tests. The retry test submits eight requests with the same key against one remaining unit and checks that only one order exists.

Stop each Java process with Ctrl+C, then use `docker compose down`. MySQL keeps its data in a named volume, including stock and previously used keys.
