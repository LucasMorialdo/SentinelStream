# SentinelStream — Real-Time Fraud Detection Engine

> 🌐 **English** · [Português (BR)](./README.pt-BR.md)

[![CI](https://github.com/LucasMorialdo/SentinelStream/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasMorialdo/SentinelStream/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-25%20LTS-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-4.2.0%20KRaft-231F20?logo=apachekafka&logoColor=white)
![MongoDB](https://img.shields.io/badge/MongoDB-8-47A248?logo=mongodb&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-Prometheus-F46800?logo=grafana&logoColor=white)
![Kubernetes](https://img.shields.io/badge/Kubernetes-Kind%20%2B%20HPA-326CE5?logo=kubernetes&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Multi--Stage-2496ED?logo=docker&logoColor=white)

An **event-driven real-time fraud detection engine** built as a Java 25 + Spring Boot 4 monorepo (`fraud-engine` + `simulator`), designed to evaluate continuous financial transaction streams (`PIX`, `CARTAO`, `BOLETO`) with low latency, polymorphic document persistence in **MongoDB**, resilient streaming via **Apache Kafka (KRaft)** with exponential retry & Dead Letter Topic (DLT), **Prometheus + Grafana** observability-as-code, and **Kubernetes** orchestration with **HorizontalPodAutoscaler (HPA)**.

---

## Architecture

```mermaid
flowchart LR
    SIM["simulator<br/>(Spring Boot 4 · :8081)<br/>Traffic & Fraud Scenarios"]
    K_IN[("Kafka: transacoes.recebidas<br/>(6 partitions · key: contaId)")]
    ENG["fraud-engine<br/>(Spring Boot 4 · :8080)<br/>Consumer Group · HPA 1..4 pods"]
    K_OUT[("Kafka: transacoes.suspeitas<br/>(3 partitions)")]
    K_DLT[("Kafka: transacoes.recebidas.dlt<br/>(6 partitions)")]
    MONGO[("MongoDB 8<br/>transacoes_audit<br/>alertas_fraude")]
    PROM["Prometheus<br/>(:9090)"]
    GRAF["Grafana<br/>(:3000)"]

    SIM -->|"acks=all · idempotent"| K_IN
    K_IN -->|"ordered per contaId"| ENG
    ENG -->|"audit, 24h window & alerts"| MONGO
    ENG -->|"score >= 70 (SUSPEITA)"| K_OUT
    ENG -->|"malformed / exhausted retries"| K_DLT
    PROM -->|"scrape /actuator/prometheus"| ENG
    GRAF -->|"PromQL dashboards & alerts"| PROM
```

---

## Key Engineering Decisions

- **Event-Driven Messaging with Apache Kafka 4.2 (KRaft, ZooKeeper-less):**
  - `transacoes.recebidas` is provisioned with **6 partitions** keyed by `contaId`, guaranteeing strict chronological ordering per account while enabling real horizontal parallelism across up to 6 `fraud-engine` pods in the `fraud-engine-group` Consumer Group.
  - Producer reliability configured with `acks=all`, `enable.idempotence=true`, and retries.
  - **Smart Error Handling (`DefaultErrorHandler`):** transient errors (e.g., temporary DB blips) use **exponential backoff** (`1s → 2s → 4s`, 3 retries) before routing to `transacoes.recebidas.dlt`; permanent payload errors (`JacksonException`, `IllegalArgumentException`) skip retries and go straight to the DLT with diagnostic headers (`kafka_dlt-exception-*`).
  - **2-Layer Consumer Idempotency:** handles Kafka's *at-least-once* delivery via fast pre-check (`existsByTransacaoId`) plus a unique index on `transacaoId` (`DuplicateKeyException` catch for race conditions).
- **Polymorphic Document Modeling in MongoDB 8:**
  - Heterogeneous payment details (`PayloadPix`, `PayloadCartao`, `PayloadBoleto`) live in the same `transacoes_audit` collection using Java 25 `sealed interface` + `record`s, `@TypeAlias`, Jackson 3 `@JsonTypeInfo`/`@JsonSubTypes`, and eager subtype registration in `MongoConfig` (`MongoMappingContext`) to prevent *cold-start* `MappingInstantiationException` on reads after restart.
  - Monetary amounts stored as native BSON **`Decimal128`** (`@Field(targetType = FieldType.DECIMAL128)`) for exact precision and native `$sum` aggregations.
  - Compound indexes `{ contaId: 1, ocorridaEm: -1 }` (fast historical window lookups) and `{ statusRevisao: 1, criadoEm: -1 }` (analyst alert queue).
- **Extensible Fraud Rules Engine (Strategy Pattern):**
  - Each rule implements `RegraAntifraude` (`@Component`) and is auto-injected into `AvaliadorFraudeService` (`List<RegraAntifraude>`), honoring the Open/Closed Principle.
  - Pure, database-agnostic rule evaluation via `ContextoAvaliacao`, enabling millisecond unit tests.
- **Audit REST API & MongoDB Aggregation Pipelines:**
  - Dynamic paginated filtering via `MongoTemplate` + `Query` + `Criteria` (including embedded-array filtering via `regrasAcionadas.codigoRegra`).
  - `/api/v1/estatisticas/resumo` powered by multi-stage **MongoDB Aggregation Pipelines** (`$group`, `$unwind`, `$project`, `$sort`, `$sum` on `Decimal128`).
  - Standardized **RFC 7807 `ProblemDetail`** error responses (`GlobalExceptionHandler`) and interactive **Swagger UI**.
- **Observability as Code (Micrometer + Prometheus + Grafana):**
  - Custom business metrics (`sentinel_transacoes_processadas_total`, `sentinel_alertas_disparados_total`, `sentinel_avaliacao_duracao_seconds` histogram for **p95/p99**, `sentinel_dlt_mensagens_total`) alongside native Kafka Consumer Lag and JVM metrics.
  - Prometheus datasource, 6-panel dashboard JSON, and DLT alert rule provisioned automatically via `infra/grafana/provisioning/`.
  - *Production note:* In production clusters, Prometheus/Grafana typically run in an isolated `monitoring` namespace (`kube-prometheus-stack` + `ServiceMonitor`) or an external observability stack so alerting remains available if the workload cluster degrades.
- **Kubernetes Orchestration & CI:**
  - Multi-stage Dockerfiles (`eclipse-temurin:25-jdk-alpine` → `25-jre-alpine`, non-root user `sentinel`, `-XX:MaxRAMPercentage=75.0`).
  - Complete Kubernetes manifests (`Namespace`, `ConfigMap`, `Secret`, `Deployment`, `Service`, Actuator `livenessProbe`/`readinessProbe`, resource `requests`/`limits`, and `HorizontalPodAutoscaler` `autoscaling/v2`).
  - **GitHub Actions CI** running parallel builds and **39 automated tests** (unit + MongoDB integration + `@EmbeddedKafka` KRaft integration) on every push/PR.

---

## Fraud Rules & Risk Scoring

| Rule (`RegraAntifraude`) | Detection Logic | Weight |
| :--- | :--- | :---: |
| **`RajadaTentativasRule`** | ≥ 4 prior transactions on the same account within the last 60 seconds (*velocity check*) | **+45** |
| **`ValorAtipicoRule`** | Exceeds payment-method cap (`PIX > 5k`, `CARTAO > 10k`, `BOLETO > 15k`) **or** `> 5×` account 24h average (with ≥ 3 prior transactions and amount ≥ 500) | **+35** |
| **`GeolocalizacaoImpossivelRule`** | Haversine distance ≥ 50 km from last transaction with implied speed `> 900 km/h` (or timestamp delta `≤ 0s`) | **+60** |

The consolidated **risk score** is capped at `100` and mapped to decisions:

| Score Range | Decision (`DecisaoAntifraude`) | Alert Severity | Side Effects |
| :---: | :---: | :---: | :--- |
| `0 – 29` | `APROVADA` | — | Persists `transacoes_audit` only |
| `30 – 69` | `REVISAO` | `MEDIA` | Persists `transacoes_audit` + `alertas_fraude` (`ABERTO`) |
| `70 – 89` | `SUSPEITA` | `ALTA` | Persists audit + alert **and** publishes to `transacoes.suspeitas` |
| `90 – 100` | `SUSPEITA` | `CRITICA` | Persists audit + alert **and** publishes to `transacoes.suspeitas` |

---

## Observability & Auto-Scaling in Action

### Grafana Dashboard (Provisioned as Code)
Real-time throughput by decision, p95/p99 evaluation latency, alerts triggered per rule, DLT count, per-partition Kafka consumer lag (`0..5`), and JVM CPU/Heap health:

![Grafana Dashboard](./docs/images/grafana.png)

### Kubernetes HPA Auto-Scaling Under Load (Kind)
Under an 8,000-transaction burst from `simulator`, `fraud-engine` CPU rises from `4%/50%` to `333%/50%`, triggering `HorizontalPodAutoscaler` scale-out from **1 → 4 pods** (all passing `/actuator/health/readiness` with zero restarts) while Kafka rebalances the 6 partitions across the replicas:

![Kubernetes HPA Auto-Scaling](./docs/images/k8s-hpa-scale.png)

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & Runtime** | Java 25 LTS (`sealed interface`, `record`, pattern matching) |
| **Framework** | Spring Boot 4.2.1 (`Web MVC`, `Spring Data MongoDB`, `Spring Kafka 4`, `Validation`, `Actuator`) |
| **Messaging** | Apache Kafka 4.2.0 (KRaft) + Kafbat Kafka UI |
| **Database** | MongoDB 8 (`Decimal128`, compound & unique indexes, Aggregation Pipeline) |
| **Observability** | Micrometer + Prometheus + Grafana (provisioned datasource, dashboard & alert rule) |
| **Container & Orchestration** | Docker (multi-stage Alpine), Docker Compose, Kubernetes (Kind + `metrics-server` + HPA) |
| **API Docs & Testing** | Springdoc OpenAPI 3.2.1 (Swagger UI), JUnit 5, Mockito, `@EmbeddedKafka`, GitHub Actions CI |

---

## Repository Structure

```text
SentinelStream/
├── fraud-engine/                # Spring Boot 4: Kafka consumer/producer, rules engine, MongoDB, REST API, metrics
│   ├── Dockerfile
│   └── src/
├── simulator/                   # Spring Boot 4: Kafka producer, continuous traffic scheduler & fraud/DLT triggers
│   ├── Dockerfile
│   └── src/
├── infra/
│   ├── prometheus/              # prometheus.yml scrape config
│   ├── grafana/                 # Auto-provisioned datasource, 6-panel dashboard JSON & DLT alert rule
│   └── k8s/                     # Kubernetes manifests (00-namespace .. 06-simulator + HPA)
├── docs/images/                 # Grafana & Kubernetes HPA screenshots
├── .github/workflows/ci.yml     # Parallel CI jobs for fraud-engine (with MongoDB 8) & simulator
├── docker-compose.yml           # Kafka KRaft, Kafka UI, MongoDB 8 (+ observability profile)
└── .env.example                 # Environment variables template
```

---

## REST API Reference

### `fraud-engine` (`http://localhost:8080/swagger-ui.html`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/v1/transacoes` | Paginated audit search with dynamic filters (`contaId`, `meioPagamento`, `decisao`, `inicio`, `fim`) |
| `GET` | `/api/v1/transacoes/{transacaoId}` | Full transaction details including polymorphic `detalhesPagamento` (`PIX`/`CARTAO`/`BOLETO`) |
| `GET` | `/api/v1/alertas` | Paginated alerts search (`statusRevisao`, `severidade`, `regra`, `contaId`) |
| `GET` | `/api/v1/alertas/{id}` | Alert details by MongoDB ID |
| `PATCH` | `/api/v1/alertas/{id}/revisao` | Analyst review (`CONFIRMADO_FRAUDE` or `FALSO_POSITIVO` + `justificativa`) |
| `GET` | `/api/v1/estatisticas/resumo` | Aggregated metrics (volume, breakdown by decision/status, triggered-rule ranking) |
| `GET` | `/actuator/prometheus` | Prometheus metrics scrape endpoint |
| `GET` | `/actuator/health/{liveness\|readiness}` | Kubernetes health probes |

### `simulator` (`http://localhost:8081/swagger-ui.html`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/simulacao/normal` | Sends 1 normal transaction (`PIX`, `CARTAO`, or `BOLETO`) |
| `POST` | `/api/v1/simulacao/rajada?contaId=...&quantidade=6` | Triggers velocity burst on a single account |
| `POST` | `/api/v1/simulacao/valor-atipico?contaId=...` | Triggers high-value `PIX` outlier |
| `POST` | `/api/v1/simulacao/viagem-impossivel?contaId=...` | Triggers São Paulo → Manaus impossible travel + high-value `PIX` (`score: 95`, `CRITICA`) |
| `POST` | `/api/v1/simulacao/corrompido?contaId=...` | Sends malformed JSON to validate immediate DLT routing & Grafana alert |
| `POST` | `/api/v1/simulacao/carga?quantidade=2000` | Publishes batch traffic (~10% anomalous) for Grafana & HPA load testing |
| `POST` | `/api/v1/simulacao/fluxo/{iniciar\|parar}` | Toggles continuous scheduled transaction stream |

---

## How to Run

### Option 1 — Local Development (Docker Compose + Observability)

1. **Create `.env` from the template:**
   ```bash
   cp .env.example .env
   ```
2. **Start infrastructure (Kafka KRaft, Kafka UI, MongoDB, Prometheus & Grafana):**
   ```bash
   docker compose --profile observability up -d
   ```
   *(Omit `--profile observability` if you only need Kafka + MongoDB.)*
3. **Run both Spring Boot applications** (in separate terminals or via IDE):
   ```bash
   cd fraud-engine && ./mvnw spring-boot:run
   cd simulator && ./mvnw spring-boot:run
   ```
4. **Access the interfaces:**
   - **Fraud Engine Swagger:** `http://localhost:8080/swagger-ui.html`
   - **Simulator Swagger:** `http://localhost:8081/swagger-ui.html`
   - **Kafka UI:** `http://localhost:8085`
   - **Prometheus:** `http://localhost:9090`
   - **Grafana:** `http://localhost:3000` *(default login in `.env.example`: `admin` / `admin`)*

---

### Option 2 — Local Kubernetes Cluster (Kind + HPA Load Test)

1. **Build local Docker images:**
   ```bash
   docker build -t sentinelstream/fraud-engine:local ./fraud-engine
   docker build -t sentinelstream/simulator:local ./simulator
   ```
2. **Create Kind cluster & load images:**
   ```bash
   kind create cluster --name sentinelstream
   kind load docker-image sentinelstream/fraud-engine:local --name sentinelstream
   kind load docker-image sentinelstream/simulator:local --name sentinelstream
   ```
3. **Install `metrics-server` (required by HPA):**
   ```bash
   kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml
   kubectl patch deployment metrics-server -n kube-system --type=json \
     -p='[{"op":"add","path":"/spec/template/spec/containers/0/args/-","value":"--kubelet-insecure-tls"}]'
   ```
   *(On Windows PowerShell 5.1, pass the JSON array via `--patch-file` to preserve double quotes.)*
4. **Deploy SentinelStream manifests:**
   ```bash
   kubectl apply -f infra/k8s/
   kubectl get pods -n sentinelstream -w
   ```
5. **Run the HPA load test:**
   ```bash
   # Terminal 1: expose simulator
   kubectl port-forward svc/simulator 8081:8081 -n sentinelstream

   # Terminal 2: watch HPA scaling live
   kubectl get hpa -n sentinelstream -w

   # Terminal 3: fire 8,000 transactions (bash / curl)
   for i in 1 2 3 4; do curl -X POST "http://localhost:8081/api/v1/simulacao/carga?quantidade=2000"; done
   ```
6. **Cleanup when done:**
   ```bash
   kind delete cluster --name sentinelstream
   ```

---

## Automated Tests

With MongoDB running (via `docker compose up -d mongodb`):

```bash
cd fraud-engine && ./mvnw verify
cd simulator && ./mvnw verify
```

- **39 automated tests** across both modules:
  - Pure unit tests for all 3 fraud rules, score composition (`AvaliadorFraudeServiceTest`), `ProcessadorTransacaoServiceTest`, `AlertaServiceTest`, and `TransacaoConsultaServiceTest`.
  - Real MongoDB integration tests validating polymorphic `@TypeAlias` serialization, `Decimal128`, unique/compound indexes (`TransacaoAuditRepositoryTest`), and Aggregation Pipelines (`EstatisticaServiceIntegrationTest`).
  - End-to-end Kafka integration tests using **`@EmbeddedKafka` (KRaft)** validating consumption, idempotency, `transacoes.suspeitas` publishing, and DLT routing (`TransacaoKafkaIntegrationTest`).
