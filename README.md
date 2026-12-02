# 🛒 JavaFest Workshop: Black Friday Meltdown — A Java Production War Game

> **Production Incident Investigation Workshop (War Game Edition)**
> **Mission:** It is 08:47 on Black Friday. High traffic flooded the ecommerce platform. Grafana alerts are firing. You and your team are on-call engineers tasked with investigating symptoms, identifying issues in the codebase, and validating fixes under live load.

---

## Workshop Workflow (Participant Loop)

1. **Start the Stack**: Launch all containers via Docker Compose.
2. **Run the Business Scenario**: Open Swagger UI and run the operation your facilitator names.
3. **Inspect Observability Signals**:
   - Check the verdict (`INCIDENT_REPRODUCED` vs `RESOLVED`) and evidence in the API response.
   - Inspect the **Workshop Incident Monitor** dashboard in Grafana.
   - Inspect structured logs and saved searches in Kibana.
4. **Investigate Code & Logs**: Locate the relevant service classes and log output.
5. **Apply Code Fix**: Modify the application source code in `src/main/java`.
6. **Rebuild & Redeploy**: Recompile the jar and recreate the API container:
   ```bash
   ./gradlew clean bootJar -x test
   docker compose up -d --build ecommerce-api
   ```
7. **Re-run & Verify**: Run the same business scenario again to verify the verdict flips to `RESOLVED`.

---

## Prerequisites

| Tool | Needed for | Check |
|---|---|---|
| Docker Engine with Compose v2 (Docker Desktop, Rancher Desktop or Colima) | running the stack | `docker version` and `docker compose version` |
| JDK 25 | building the jar (Gradle toolchain is Java 25) | `java -version` |
| curl, jq | the commands in this guide | `curl --version` and `jq --version` |

Host ports that must be free: `8080`, `5432`, `9092`, `9090`, `3000`, `9200`, `5601`, `9411`, `5044`.

```bash
lsof -ti :8080,5432,9092,9090,3000,9200,5601,9411,5044 | xargs kill -9
```

## Quick Start

The `Dockerfile` copies `build/libs/*.jar`, so build the jar before building the image:

```bash
./gradlew clean bootJar -x test
docker compose up -d --build
```

Wait for all containers to report healthy:

```bash
docker compose ps
curl -s http://localhost:8080/actuator/health | jq .
```

### Service Access Points

| Service | URL | Credentials |
|---|---|---|
| Ecommerce API | http://localhost:8080 | None |
| Swagger UI | http://localhost:8080/swagger-ui.html | None (Participant group) |
| Grafana | http://localhost:3000 | `admin` / `workshop2026` |
| Kibana | http://localhost:5601 | None |
| Prometheus | http://localhost:9090 | None |
| Zipkin | http://localhost:9411 | None |
| PostgreSQL | localhost:5432 (db `ecommerce_db`) | `ecommerce` / `workshop2026` |

---

## Running a Workshop Scenario

Your facilitator gives you the business situation and tells you which operation to run in Swagger UI (**http://localhost:8080/swagger-ui.html**, Participant API). Run it, read the response and the observability tools, find the cause, fix it, then run the same operation again.

The response reports a `verdict` of `INCIDENT_REPRODUCED` while the problem is present and `RESOLVED` once the fix works, with caller-side counts, latency and status codes in `evidence`. The detailed signals that explain the cause are in Grafana.

## Observability Tools

### Grafana Dashboards

1. Open **http://localhost:3000** (login: `admin` / `workshop2026`).
2. Navigate to **Dashboards** → **Workshop** → **Workshop Incident Monitor**.
3. View the **Overview** table and specific incident rows (`INC-ECOM-001` through `INC-ECOM-025`):
   - **Verdict Runs**: Stat panel showing counts of `INCIDENT_REPRODUCED` (red) vs `RESOLVED` (green).
   - **Primary Signal**: Live timeseries panel displaying relevant metrics (HTTP 5xx rates, latency percentiles, connection pool metrics, queue lag, CPU, etc.).
   - **Run Evidence**: Gauge panel plotting numeric evidence keys from the most recent trigger run.

### Kibana Logs

1. Open **http://localhost:5601**.
2. Navigate to **Discover**.
3. Select the pre-provisioned data view `ecommerce-logs-*` or use saved searches:
   - **workshop-verdicts-overview**: All incident start and finish events with verdicts.
   - **workshop-inc-ecom-001** through **workshop-inc-ecom-025**: Filtered structured log streams for specific incidents (`workshop.incident : "INC-ECOM-0NN"`).
4. Review key fields: `workshop.incident`, `workshop.verdict`, `correlationId`, `level`, `message`, `stack_trace`.

### Investigating One Run with `correlationId`

Every run returns a `correlationId` in the Swagger response. Every log line written for that run carries it, including the SQL statements and any exceptions, so you can follow a single run in Kibana without reading container logs.

1. Run the operation in Swagger and copy `correlationId` from the response.
2. In Kibana **Discover**, open the saved search **Workshop SQL statements** (all SQL) or **Workshop errors and exceptions** (WARN, ERROR and stack traces).
3. Add the filter `correlationId : "<paste the id>"` and set the time range to the last 15 minutes.
4. Add columns `thread_name`, `message` and `stack_trace` from the field list.

Useful filters:

| Question | Filter |
|---|---|
| Every SQL statement of one run | `correlationId : "<id>"` and `logger_name : "org.hibernate.SQL"` |
| Everything one run logged, in order | `correlationId : "<id>"` (sort by `@timestamp` ascending) |
| Errors and stack traces of one run | `correlationId : "<id>"` and (`level : "ERROR"` or `level : "WARN"` or `stack_trace : *`) |
| Which exception classes occurred | `correlationId : "<id>"` and `level : "ERROR"`, then visualise `logger_name` in the field list |
| One request inside the run | add `thread_name : "<thread from a line you picked>"` |

A run executes many requests at the same time and each request uses its own thread. To count statements for a single request, pick one `thread_name` from the SQL lines and add it to the filter. For a database error, read the `SqlExceptionHelper` lines first, then open the `stack_trace` of the matching `WARN` line for the same `correlationId`.

Container logs hold the same lines: `docker compose logs ecommerce-api 2>&1 | grep <correlationId>`.

---

## Operational Commands

```bash
docker compose up -d                  # start services
docker compose stop                   # stop services (preserves containers/volumes)
docker compose start                  # resume stopped services
docker compose restart ecommerce-api  # restart API container
docker compose down                   # stop and remove containers
docker compose down -v                # wipe containers and reset database volume

docker compose logs -f ecommerce-api
docker compose logs --tail 100 kafka
docker compose logs --tail 100 postgres

./gradlew test
./gradlew test --tests "com.javafest.ecommerce.service.OrderServiceTest"
```

---

## Standard Business Endpoints

### Products
```
GET  /api/products          - List all products
GET  /api/products/{id}     - Get product by ID
PUT  /api/products/{id}/stock?quantity=N  - Update stock
```

### Orders
```
POST /api/orders            - Place an order
GET  /api/orders/{ref}      - Get order by reference
GET  /api/orders/customer/{customerId}  - Get customer orders
```

### Cart
```
GET  /api/cart/{customerId}             - Get cart
POST /api/cart/{customerId}/items       - Add item to cart
POST /api/cart/{customerId}/apply-coupon?code=FLASH20  - Apply coupon
```

---

## Architecture

The ecommerce-api is a Spring Boot 3.x application running on Java 25 with Virtual Threads enabled. It provides order management, product catalog, cart services, payment integration, and a workshop incident evaluation suite backed by PostgreSQL, Apache Kafka, Prometheus, Grafana, and the ELK stack.

```mermaid
graph TB
    subgraph Client
        HTTP[REST Client / Swagger UI]
    end

    subgraph App["ecommerce-api (Java 25, Virtual Threads)"]
        direction TB
        WC[WorkshopIncidentController] --> WS[WorkshopIncidentService]
        WS --> SC[Incident Scenarios 001-025]
        PC[ProductController] --> PS[ProductService]
        OC[OrderController] --> OS[OrderService]
        CC[CartController] --> CS[CartService]
        PS --> PR[ProductRepository]
        OS --> OR[OrderRepository]
        OS --> KP[OrderEventProducer]
        KC[OrderEventConsumer] --> OR
        METER[Micrometer Registry]
    end

    subgraph Storage
        PG[(PostgreSQL :5432)]
    end

    subgraph Messaging
        KAFKA[Apache Kafka KRaft :9092]
    end

    subgraph Observability
        PROM[Prometheus :9090]
        GRAFANA[Grafana :3000]
        ES[Elasticsearch :9200]
        LOGSTASH[Logstash :5044]
        KIBANA[Kibana :5601]
    end

    HTTP --> WC
    HTTP --> PC
    HTTP --> OC
    HTTP --> CC
    PR --> PG
    OR --> PG
    KP --> KAFKA
    KAFKA --> KC
    METER --> PROM
    PROM --> GRAFANA
    App -->|JSON logs via TCP| LOGSTASH
    LOGSTASH --> ES
    ES --> KIBANA
```

### Technology Stack

| Layer | Technology | Version |
|---|---|---|
| Runtime | Java | 25 |
| Framework | Spring Boot | 3.3.x |
| Build | Gradle | 8.x |
| Database | PostgreSQL | 16 |
| ORM | Spring Data JPA / Hibernate | 6.x |
| Messaging | Apache Kafka | 3.7.x (KRaft) |
| Metrics | Micrometer + Prometheus | 1.13.x |
| Logging | Logback + logstash-logback-encoder | 7.x |
| Security | Spring Security | 6.x |
| API Docs | Springdoc OpenAPI (Swagger UI) | 2.5.x |

### Workshop Evaluation Model

The application includes an in-process incident evaluation runner reached through bulk operations inside the normal features (Orders, Payments, Cart, Products, Search).

- Executes isolated load scenarios against service layers and database entities using virtual threads.
- Computes runtime evidence (success/error counts, latencies, state verification) and returns a verdict (`INCIDENT_REPRODUCED` vs `RESOLVED`).
- Emits Micrometer metrics `workshop_incident_runs_total{incident, verdict}` and `workshop_incident_evidence{incident, signal}` scraped by Prometheus.
- Emits structured log events with MDC fields `workshop.incident`, `workshop.verdict`, and `correlationId` to Logstash and Elasticsearch.

### Observability Endpoints

- **Metrics:** `/actuator/prometheus` (scraped by Prometheus every 10 seconds)
- **Health Checks:** `/actuator/health` (database, Kafka, and disk status)

---

## AI features

The platform embeds five AI components built with Spring AI, Ollama (Llama 3.1 for chat, `mxbai-embed-large` for embeddings) and a pgvector store.

| Component | Endpoint | Access |
|---|---|---|
| AI Shopping Assistant | `POST /api/ai/assistant/chat` | public |
| AI Product Search | `GET /api/ai/search?query=...` | public |
| AI Support Agent | `POST /api/ai/support/chat` | public |
| AI Incident Copilot | `POST /api/admin/ai/copilot` | ADMIN |
| AI Checkout Failure Analyzer | runs when `POST /api/orders` fails; `GET /api/admin/ai/checkout-failures` | ADMIN |

```bash
docker compose up -d postgres ollama
docker compose exec ollama ollama pull llama3.1
docker compose exec ollama ollama pull mxbai-embed-large
./gradlew bootRun
```

Products, reviews and the runbooks in `src/main/resources/ai/runbooks` are indexed into the vector store at startup. Set `OLLAMA_BASE_URL` to point at another Ollama host and `workshop.ai.index-on-startup=false` to skip indexing.

---

## 🤖 AI Prompting Playbook for Participants

When collaborating with an AI co-pilot during incident triage, use these battle-tested prompting patterns:

### 1. Log & Metric Grounding Prompt
```text
Act as a Principal Site Reliability Engineer. Our Spring Boot 3.x / Java 25 microservice is experiencing an incident during Black Friday traffic.
Here are the observed Prometheus metrics:
[Paste PromQL output or Grafana panel summary]

Here are the relevant application log lines:
[Paste Kibana / Logstash JSON logs]

Analyze the system behavior. What distributed systems or concurrency failure mode fits this profile? List your top 3 hypotheses.
```

### 2. Concurrency Stress-Test Generator Prompt
```text
Given the following Java service method:
[Paste Java method snippet]

Write a concurrent JUnit 5 test using ExecutorService and CountDownLatch with 20 parallel threads that proves whether this method is safe under race conditions.
```

### 3. Verification & Challenge Prompt
```text
You suggested a fix using [suggested approach].
What are the edge cases under high concurrent load (e.g., database connection pool exhaustion, Kafka partition rebalancing, or cache stampede)? Provide defensive alternatives.
```

