# Order & Inventory API

A REST API for an online store's products, stock and orders, built with Java 21 and Spring Boot 3.

Placing an order reserves stock in a single transaction: if any line lacks stock, nothing is reserved. Cancelling an order puts every unit back. Optimistic locking prevents two concurrent orders from both taking the last unit.

## Stack

- Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Actuator)
- MySQL 8 with Flyway migrations
- JUnit 5, MockMvc and H2 for tests
- OpenAPI / Swagger UI (springdoc)
- Docker and Docker Compose
- GitHub Actions CI (build, tests and Docker image)

## Run it

With Docker (starts MySQL and the API):

```bash
docker compose up --build
```

Without Docker for the app (needs a MySQL database; see `application.yml` for the `DB_URL`, `DB_USER` and `DB_PASSWORD` variables):

```bash
mvn spring-boot:run
```

Then open:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health check: http://localhost:8080/actuator/health

## Tests

```bash
mvn verify
```

The integration tests run the whole API over HTTP against an in-memory H2 database migrated by the same Flyway scripts.

## Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/api/products` | Create a product (SKU is unique, stored in upper case) |
| GET | `/api/products` | List products, paged; `?lowStock=5` returns products with 5 units or fewer |
| GET | `/api/products/{id}` | Get a product |
| PUT | `/api/products/{id}` | Update name and price |
| POST | `/api/products/{id}/stock-adjustments` | Add or remove units: `{"delta": 10}` or `{"delta": -2}` |
| POST | `/api/orders` | Place an order and reserve stock |
| GET | `/api/orders/{id}` | Get an order with its lines and total |
| POST | `/api/orders/{id}/cancel` | Cancel an order and return its stock |

Example order:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items": [{"productId": 1, "quantity": 2}, {"productId": 2, "quantity": 1}]}'
```

Errors use the standard problem-detail format (RFC 9457):

| Status | When |
|---|---|
| 400 | Invalid input; `errors` lists each field |
| 404 | Product or order not found |
| 409 | Not enough stock, duplicate SKU, order already cancelled, or a concurrent update |

## Design notes

- **Prices are copied into each order line**, so changing a product's price does not change past orders.
- **Stock rules live in the entity** (`Product.adjustStock`), so every path that changes stock follows the same rule: it can never go below zero. The database also enforces this with a `CHECK` constraint.
- **Repeated products in one order** are merged into a single line.

## How I built it

I built this project with AI assistance (Claude Code), the same way I work day to day: I defined the design, reviewed every change and verified it with tests.
