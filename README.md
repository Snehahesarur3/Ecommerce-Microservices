# E-commerce Microservices

An e-commerce backend split into independent Spring Boot microservices, using **Spring Cloud (Eureka, Gateway, OpenFeign)**, **Kafka** for asynchronous events and **PostgreSQL with a database per service**.

## Target architecture
```
                         ┌──────────────────────┐
  Client ── :9000 ─────► │     API Gateway      │  routing, (later) JWT auth + rate limiting
                         └──────────┬───────────┘
                                    │ lb://service-name  (looked up in Eureka)
        ┌───────────────┬───────────┼───────────────┬────────────────┐
        ▼               ▼           ▼               ▼                │
  user-service    product-service  order-service  payment-service    │
     :8102            :8101          :8103   │        :8104          │
   user_db          product_db     order_db  │      payment_db       │
                         ▲      OpenFeign ───┘           ▲           │
                         │   (price + stock check)       │           │
                         └──────── Kafka events ─────────┘           │
                       order.created → payment.completed / failed    │
                                                                     │
                         ┌──────────────────────┐                    │
                         │ Discovery (Eureka)   │ ◄── every service registers here
                         │       :8761          │
                         └──────────────────────┘
```

## Build plan
| Step | What | Concepts |
|---|---|---|
| **1 ✅** | Parent POM, Eureka discovery server, API Gateway, **product-service** | Service discovery, gateway routing, database per service |
| **2 ✅** | **user-service**: register/login (BCrypt), JWT issued by user-service and verified at the gateway | Edge authentication, identity propagation via headers |
| **3 ✅** | **order-service**: reserves stock in product-service with **OpenFeign**, compensates on failure | Synchronous service-to-service calls, atomic stock reservation |
| 4 | **payment-service** + **Kafka**: order → payment → confirm or cancel | Choreography **saga**, eventual consistency, compensation |
| 5 | Dockerfiles for every service, one `docker compose up`, Zipkin tracing | Containerisation, distributed tracing |
| 6 | Tests (unit + Testcontainers), README polish | Quality |

## Run everything (Steps 1–3)
Prerequisites: Java 21, Maven, Docker Desktop.

```bash
docker compose up -d                       # PostgreSQL on :25432 with product_db, user_db, order_db, payment_db
mvn -pl discovery-server spring-boot:run   # terminal 1  → http://localhost:8761
mvn -pl product-service spring-boot:run    # terminal 2
mvn -pl user-service spring-boot:run       # terminal 3
mvn -pl order-service spring-boot:run      # terminal 4
mvn -pl api-gateway spring-boot:run        # terminal 5  → storefront at http://localhost:9000
```
Start Eureka first. After that, the services can start in any order.

Demo admin (local only): `admin@shopsphere.dev` / `Admin@12345`

## Security model
- **user-service** checks the password (BCrypt) and issues a signed **JWT** (HS256, 2 hours) with `sub`, `email`, `roles`.
- **API Gateway** verifies every token (signature, expiry, issuer) before routing:
  - `GET /api/products/**`, `/api/auth/**`: public
  - `POST/PUT/DELETE /api/products/**`: **ADMIN** only
  - all other `/api/**`: signed-in users
- The gateway removes any client-sent `X-User-*` headers, then adds `X-User-Id`, `X-User-Email`, `X-User-Roles` from the verified token. Services trust only these.
- `/internal/**` (service-to-service stock API) is **not routed** by the gateway.

## Placing an order (Step 3)
```
POST /api/orders  →  gateway (JWT ok)  →  order-service
   for each line:  OpenFeign → product-service /internal/products/{id}/reserve
                   (single atomic UPDATE ... WHERE stock >= qty)
   all reserved?   save order (prices come from product-service, never from the client)
   any failure?    release every reservation already made  (compensation)
```

## API (through the gateway)
| Method | URL |
|---|---|
| GET | `http://localhost:9000/api/products` |
| GET | `http://localhost:9000/api/products?category=electronics&page=0&size=5` |
| GET | `http://localhost:9000/api/products/1` |
| POST | `http://localhost:9000/api/products` (admin) |
| PUT | `http://localhost:9000/api/products/{id}` (admin) |
| DELETE | `http://localhost:9000/api/products/{id}` (admin) |
| POST | `http://localhost:9000/api/auth/register` |
| POST | `http://localhost:9000/api/auth/login` |
| GET | `http://localhost:9000/api/users/me` (signed in) |
| POST | `http://localhost:9000/api/orders` (signed in) |
| GET | `http://localhost:9000/api/orders` (signed in) |

See `requests.http` for ready-made requests.

## Ports
| Service | Port |
|---|---|
| API Gateway | 9000 |
| Eureka dashboard | 8761 |
| product-service | 8101 |
| user-service | 8102 |
| order-service | 8103 |
| payment-service | 8104 (step 4) |
| PostgreSQL | 25432 |
