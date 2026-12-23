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
| 2 | **user-service**: register/login, JWT validated at the gateway | Edge authentication |
| 3 | **order-service**: calls product-service with **OpenFeign** to check price and stock | Synchronous service-to-service calls, Resilience4j circuit breaker |
| 4 | **payment-service** + **Kafka**: order → payment → confirm or cancel | Choreography **saga**, eventual consistency, compensation |
| 5 | Dockerfiles for every service, one `docker compose up`, Zipkin tracing | Containerisation, distributed tracing |
| 6 | Tests (unit + Testcontainers), README polish | Quality |

## Step 1: run it
Prerequisites: Java 21, Maven, Docker Desktop.

```bash
docker compose up -d                       # PostgreSQL on :25432 with product_db, user_db, order_db, payment_db
mvn -pl discovery-server spring-boot:run   # terminal 1  → http://localhost:8761
mvn -pl product-service spring-boot:run    # terminal 2  → registers in Eureka
mvn -pl api-gateway spring-boot:run        # terminal 3  → http://localhost:9000
```
Start them in this order: the registry first, then the services.

## Step 1: try it (through the gateway)
| Method | URL |
|---|---|
| GET | `http://localhost:9000/api/products` |
| GET | `http://localhost:9000/api/products?category=electronics&page=0&size=5` |
| GET | `http://localhost:9000/api/products/1` |
| POST | `http://localhost:9000/api/products` |
| PUT | `http://localhost:9000/api/products/{id}` |
| DELETE | `http://localhost:9000/api/products/{id}` |

See `requests.http` for ready-made requests.

## Ports
| Service | Port |
|---|---|
| API Gateway | 9000 |
| Eureka dashboard | 8761 |
| product-service | 8101 |
| user-service | 8102 (step 2) |
| order-service | 8103 (step 3) |
| payment-service | 8104 (step 4) |
| PostgreSQL | 25432 |
