# SentinelStream — Motor Antifraude em Tempo Real

> 🌐 [English](./README.md) · **Português (BR)**

[![CI](https://github.com/LucasMorialdo/SentinelStream/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasMorialdo/SentinelStream/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-25%20LTS-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-4.2.0%20KRaft-231F20?logo=apachekafka&logoColor=white)
![MongoDB](https://img.shields.io/badge/MongoDB-8-47A248?logo=mongodb&logoColor=white)
![Grafana](https://img.shields.io/badge/Grafana-Prometheus-F46800?logo=grafana&logoColor=white)
![Kubernetes](https://img.shields.io/badge/Kubernetes-Kind%20%2B%20HPA-326CE5?logo=kubernetes&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Multi--Stage-2496ED?logo=docker&logoColor=white)

**Motor antifraude em tempo real orientado a eventos** construído como um monorepo Java 25 + Spring Boot 4 (`fraud-engine` + `simulator`), projetado para avaliar fluxos contínuos de transações financeiras (`PIX`, `CARTAO`, `BOLETO`) com baixa latência, persistência documental polimórfica no **MongoDB**, streaming resiliente com **Apache Kafka (KRaft)** (retry exponencial e Dead Letter Topic), observabilidade como código com **Prometheus + Grafana** e orquestração em **Kubernetes** com **HorizontalPodAutoscaler (HPA)**.

---

## Arquitetura

```mermaid
flowchart LR
    SIM["simulator<br/>(Spring Boot 4 · :8081)<br/>Tráfego & Cenários de Fraude"]
    K_IN[("Kafka: transacoes.recebidas<br/>(6 partições · chave: contaId)")]
    ENG["fraud-engine<br/>(Spring Boot 4 · :8080)<br/>Consumer Group · HPA 1..4 pods"]
    K_OUT[("Kafka: transacoes.suspeitas<br/>(3 partições)")]
    K_DLT[("Kafka: transacoes.recebidas.dlt<br/>(6 partições)")]
    MONGO[("MongoDB 8<br/>transacoes_audit<br/>alertas_fraude")]
    PROM["Prometheus<br/>(:9090)"]
    GRAF["Grafana<br/>(:3000)"]

    SIM -->|"acks=all · idempotente"| K_IN
    K_IN -->|"ordenado por contaId"| ENG
    ENG -->|"auditoria, janela 24h e alertas"| MONGO
    ENG -->|"score >= 70 (SUSPEITA)"| K_OUT
    ENG -->|"malformado / retries esgotados"| K_DLT
    PROM -->|"scrape /actuator/prometheus"| ENG
    GRAF -->|"dashboards PromQL & alertas"| PROM
```

---

## Principais Decisões de Engenharia

- **Mensageria Orientada a Eventos com Apache Kafka 4.2 (KRaft, sem ZooKeeper):**
  - `transacoes.recebidas` criado com **6 partições** e chave `contaId`, garantindo ordenação cronológica estrita por conta enquanto permite paralelismo real entre até 6 pods do `fraud-engine` no Consumer Group `fraud-engine-group`.
  - Confiabilidade no produtor com `acks=all`, `enable.idempotence=true` e `retries`.
  - **Tratamento inteligente de erros (`DefaultErrorHandler`):** falhas transitórias aplicam **backoff exponencial** (`1s → 2s → 4s`, 3 tentativas) antes de seguir para `transacoes.recebidas.dlt`; erros permanentes (`JacksonException`, `IllegalArgumentException`) vão direto para a DLT com headers de diagnóstico (`kafka_dlt-exception-*`).
  - **Idempotência em 2 camadas:** protege contra entrega *at-least-once* via checagem rápida (`existsByTransacaoId`) + índice único em `transacaoId` (`catch DuplicateKeyException` para *race conditions*).
- **Modelagem Documental Polimórfica no MongoDB 8:**
  - Payloads heterogêneos (`PayloadPix`, `PayloadCartao`, `PayloadBoleto`) convivem na coleção `transacoes_audit` via `sealed interface` + `record` (Java 25), `@TypeAlias`, Jackson 3 (`@JsonTypeInfo`/`@JsonSubTypes`) e registro antecipado dos subtipos no `MongoConfig` (`MongoMappingContext`) para evitar `MappingInstantiationException` em leituras *cold-start* após reinicializações.
  - Valores monetários persistidos em BSON **`Decimal128`** (`@Field(targetType = FieldType.DECIMAL128)`) para precisão exata e agregações `$sum` nativas.
  - Índices compostos `{ contaId: 1, ocorridaEm: -1 }` (consultas rápidas de janela histórica) e `{ statusRevisao: 1, criadoEm: -1 }` (fila de revisão do analista).
- **Motor de Regras Extensível (*Strategy Pattern*):**
  - Cada regra implementa `RegraAntifraude` (`@Component`) e é injetada automaticamente em `AvaliadorFraudeService` (`List<RegraAntifraude>`), seguindo o *Open/Closed Principle*.
  - Avaliação pura e desacoplada do banco via `ContextoAvaliacao`, permitindo testes unitários em milissegundos.
- **API REST de Auditoria & MongoDB Aggregation Pipelines:**
  - Filtros dinâmicos paginados com `MongoTemplate` + `Query` + `Criteria` (incluindo busca em array embutido via `regrasAcionadas.codigoRegra`).
  - `/api/v1/estatisticas/resumo` usando **Aggregation Pipelines** (`$group`, `$unwind`, `$project`, `$sort` e `$sum` sobre `Decimal128`).
  - Erros padronizados em **RFC 7807 (`ProblemDetail`)** via `GlobalExceptionHandler` e documentação interativa no **Swagger UI**.
- **Observabilidade como Código (Micrometer + Prometheus + Grafana):**
  - Métricas customizadas de negócio (`sentinel_transacoes_processadas_total`, `sentinel_alertas_disparados_total`, histograma `sentinel_avaliacao_duracao_seconds` para **p95/p99**, `sentinel_dlt_mensagens_total`) além de Kafka Consumer Lag e métricas da JVM.
  - Datasource Prometheus, dashboard JSON de 6 painéis e regra de alerta de DLT provisionados automaticamente em `infra/grafana/provisioning/`.
  - *Nota de produção:* em ambientes produtivos, Prometheus e Grafana costumam rodar em um namespace dedicado (`monitoring` com `kube-prometheus-stack` + `ServiceMonitor`) ou em stack/cluster externo para não caírem junto com a aplicação monitorada.
- **Kubernetes & CI:**
  - `Dockerfile`s multi-stage (`eclipse-temurin:25-jdk-alpine` → `25-jre-alpine`, usuário não-root `sentinel`, `-XX:MaxRAMPercentage=75.0`).
  - Manifests completos (`Namespace`, `ConfigMap`, `Secret`, `Deployment`, `Service`, probes `/actuator/health/liveness` e `readiness`, `requests`/`limits` e `HorizontalPodAutoscaler` `autoscaling/v2`).
  - **GitHub Actions CI** executando builds paralelos e **39 testes automatizados** (unitários + integração MongoDB + integração `@EmbeddedKafka` KRaft) a cada push/PR.

---

## Regras Antifraude & Pontuação de Risco

| Regra (`RegraAntifraude`) | Lógica de Detecção | Peso |
| :--- | :--- | :---: |
| **`RajadaTentativasRule`** | ≥ 4 transações anteriores na mesma conta nos últimos 60 segundos (*velocity check*) | **+45** |
| **`ValorAtipicoRule`** | Acima do teto por meio (`PIX > 5k`, `CARTAO > 10k`, `BOLETO > 15k`) **ou** `> 5×` a média de 24h da conta (com ≥ 3 transações prévias e valor ≥ 500) | **+35** |
| **`GeolocalizacaoImpossivelRule`** | Distância Haversine ≥ 50 km da última transação com velocidade implícita `> 900 km/h` (ou intervalo `≤ 0s`) | **+60** |

O **score consolidado** é limitado em `100` e define a decisão:

| Faixa de Score | Decisão (`DecisaoAntifraude`) | Severidade | Efeitos |
| :---: | :---: | :---: | :--- |
| `0 – 29` | `APROVADA` | — | Grava apenas `transacoes_audit` |
| `30 – 69` | `REVISAO` | `MEDIA` | Grava `transacoes_audit` + `alertas_fraude` (`ABERTO`) |
| `70 – 89` | `SUSPEITA` | `ALTA` | Grava auditoria + alerta **e** publica em `transacoes.suspeitas` |
| `90 – 100` | `SUSPEITA` | `CRITICA` | Grava auditoria + alerta **e** publica em `transacoes.suspeitas` |

---

## Observabilidade & Autoescalonamento na Prática

### Dashboard Grafana (Provisionado como Código)
Throughput por decisão, latência p95/p99 de avaliação, alertas por regra, volume na DLT, *consumer lag* por partição (`0..5`) e saúde da JVM (CPU e Heap):

![Dashboard Grafana](./docs/images/grafana.png)

### Autoescalonamento HPA no Kubernetes (Kind)
Sob rajada de 8.000 transações geradas pelo `simulator`, a CPU do `fraud-engine` salta de `4%/50%` para `333%/50%` e o `HorizontalPodAutoscaler` escala automaticamente de **1 → 4 pods** (todos passando pelo `/actuator/health/readiness` com zero restarts) enquanto o Kafka rebalanceia as 6 partições entre as réplicas:

![Autoescalonamento HPA no Kubernetes](./docs/images/k8s-hpa-scale.png)

---

## Stack Tecnológica

| Camada | Tecnologia |
| :--- | :--- |
| **Linguagem & Runtime** | Java 25 LTS (`sealed interface`, `record`, pattern matching) |
| **Framework** | Spring Boot 4.2.1 (`Web MVC`, `Spring Data MongoDB`, `Spring Kafka 4`, `Validation`, `Actuator`) |
| **Mensageria** | Apache Kafka 4.2.0 (KRaft) + Kafbat Kafka UI |
| **Banco de Dados** | MongoDB 8 (`Decimal128`, índices únicos/compostos, Aggregation Pipeline) |
| **Observabilidade** | Micrometer + Prometheus + Grafana (datasource, dashboard e alerta provisionados) |
| **Containers & Orquestração** | Docker (multi-stage Alpine), Docker Compose, Kubernetes (Kind + `metrics-server` + HPA) |
| **Docs & Testes** | Springdoc OpenAPI 3.2.1 (Swagger UI), JUnit 5, Mockito, `@EmbeddedKafka`, GitHub Actions CI |

---

## Estrutura do Repositório

```text
SentinelStream/
├── fraud-engine/                # Spring Boot 4: consumer/producer Kafka, motor de regras, MongoDB, API REST, métricas
│   ├── Dockerfile
│   └── src/
├── simulator/                   # Spring Boot 4: produtor Kafka, scheduler contínuo e endpoints de cenários/carga
│   ├── Dockerfile
│   └── src/
├── infra/
│   ├── prometheus/              # prometheus.yml (scrape do /actuator/prometheus)
│   ├── grafana/                 # Provisioning automático de datasource, dashboard JSON (6 painéis) e alerta DLT
│   └── k8s/                     # Manifests Kubernetes (00-namespace .. 06-simulator + HPA)
├── docs/images/                 # Prints reais do Grafana e do HPA no Kubernetes
├── .github/workflows/ci.yml     # Jobs paralelos de CI para fraud-engine (com MongoDB 8) e simulator
├── docker-compose.yml           # Kafka KRaft, Kafka UI, MongoDB 8 (+ profile observability)
└── .env.example                 # Modelo de variáveis de ambiente
```

---

## Referência da API REST

### `fraud-engine` (`http://localhost:8080/swagger-ui.html`)
| Método | Endpoint | Descrição |
| :--- | :--- | :--- |
| `GET` | `/api/v1/transacoes` | Listagem paginada com filtros dinâmicos (`contaId`, `meioPagamento`, `decisao`, `inicio`, `fim`) |
| `GET` | `/api/v1/transacoes/{transacaoId}` | Detalhe completo incluindo `detalhesPagamento` polimórfico (`PIX`/`CARTAO`/`BOLETO`) |
| `GET` | `/api/v1/alertas` | Listagem paginada de alertas (`statusRevisao`, `severidade`, `regra`, `contaId`) |
| `GET` | `/api/v1/alertas/{id}` | Detalhe do alerta por ID |
| `PATCH` | `/api/v1/alertas/{id}/revisao` | Revisão do analista (`CONFIRMADO_FRAUDE` ou `FALSO_POSITIVO` + `justificativa`) |
| `GET` | `/api/v1/estatisticas/resumo` | Resumo agregado (volume total, distribuição por decisão/status e ranking de regras) |
| `GET` | `/actuator/prometheus` | Endpoint de métricas para o Prometheus |
| `GET` | `/actuator/health/{liveness\|readiness}` | Health probes para o Kubernetes |

### `simulator` (`http://localhost:8081/swagger-ui.html`)
| Método | Endpoint | Descrição |
| :--- | :--- | :--- |
| `POST` | `/api/v1/simulacao/normal` | Envia 1 transação normal (`PIX`, `CARTAO` ou `BOLETO`) |
| `POST` | `/api/v1/simulacao/rajada?contaId=...&quantidade=6` | Dispara rajada de tentativas na mesma conta |
| `POST` | `/api/v1/simulacao/valor-atipico?contaId=...` | Dispara `PIX` de valor atípico |
| `POST` | `/api/v1/simulacao/viagem-impossivel?contaId=...` | Dispara viagem impossível São Paulo → Manaus + `PIX` alto (`score: 95`, `CRITICA`) |
| `POST` | `/api/v1/simulacao/corrompido?contaId=...` | Envia JSON malformado para validar roteamento direto à DLT e alerta no Grafana |
| `POST` | `/api/v1/simulacao/carga?quantidade=2000` | Envia lote de tráfego (~10% anômalo) para testes no Grafana e no HPA |
| `POST` | `/api/v1/simulacao/fluxo/{iniciar\|parar}` | Liga/desliga o fluxo agendado contínuo |

---

## Como Executar

### Opção 1 — Desenvolvimento Local (Docker Compose + Observabilidade)

1. **Crie o `.env` a partir do modelo:**
   ```bash
   cp .env.example .env
   ```
2. **Suba a infraestrutura (Kafka KRaft, Kafka UI, MongoDB, Prometheus e Grafana):**
   ```bash
   docker compose --profile observability up -d
   ```
   *(Remova `--profile observability` se quiser subir apenas Kafka + MongoDB.)*
3. **Suba os dois serviços Spring Boot** (em terminais separados ou pelo Eclipse):
   ```bash
   cd fraud-engine && ./mvnw spring-boot:run
   cd simulator && ./mvnw spring-boot:run
   ```
4. **Acesse as interfaces:**
   - **Swagger `fraud-engine`:** `http://localhost:8080/swagger-ui.html`
   - **Swagger `simulator`:** `http://localhost:8081/swagger-ui.html`
   - **Kafka UI:** `http://localhost:8085`
   - **Prometheus:** `http://localhost:9090`
   - **Grafana:** `http://localhost:3000` *(credenciais padrão no `.env.example`: `admin` / `admin`)*

---

### Opção 2 — Kubernetes Local (Kind + Teste de Carga no HPA)

1. **Gere as imagens Docker locais:**
   ```bash
   docker build -t sentinelstream/fraud-engine:local ./fraud-engine
   docker build -t sentinelstream/simulator:local ./simulator
   ```
2. **Crie o cluster Kind e carregue as imagens:**
   ```bash
   kind create cluster --name sentinelstream
   kind load docker-image sentinelstream/fraud-engine:local --name sentinelstream
   kind load docker-image sentinelstream/simulator:local --name sentinelstream
   ```
3. **Instale o `metrics-server` (obrigatório para o HPA):**
   ```bash
   kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml
   kubectl patch deployment metrics-server -n kube-system --type=json \
     -p='[{"op":"add","path":"/spec/template/spec/containers/0/args/-","value":"--kubelet-insecure-tls"}]'
   ```
   *(No PowerShell 5.1 do Windows, passe o JSON via `--patch-file` para preservar as aspas duplas.)*
4. **Aplique os manifests do SentinelStream:**
   ```bash
   kubectl apply -f infra/k8s/
   kubectl get pods -n sentinelstream -w
   ```
5. **Execute o teste de carga do HPA:**
   ```powershell
   # Terminal 1: expor o simulator
   kubectl port-forward svc/simulator 8081:8081 -n sentinelstream

   # Terminal 2: acompanhar o HPA escalando ao vivo
   kubectl get hpa -n sentinelstream -w

   # Terminal 3: disparar 8.000 transações
   1..4 | ForEach-Object { Invoke-RestMethod -Method Post "http://localhost:8081/api/v1/simulacao/carga?quantidade=2000" }
   ```
6. **Limpeza após os testes:**
   ```bash
   kind delete cluster --name sentinelstream
   ```

---

## Testes Automatizados

Com o MongoDB rodando (`docker compose up -d mongodb`):

```bash
cd fraud-engine && ./mvnw verify
cd simulator && ./mvnw verify
```

- **39 testes automatizados** nos dois módulos:
  - Testes unitários puros para as 3 regras antifraude, composição de score (`AvaliadorFraudeServiceTest`), `ProcessadorTransacaoServiceTest`, `AlertaServiceTest` e `TransacaoConsultaServiceTest`.
  - Testes de integração reais com MongoDB validando polimorfismo `@TypeAlias`, `Decimal128`, índices únicos/compostos (`TransacaoAuditRepositoryTest`) e Aggregation Pipelines (`EstatisticaServiceIntegrationTest`).
  - Testes de integração de ponta a ponta no Kafka usando **`@EmbeddedKafka` (KRaft)** validando consumo, idempotência, publicação em `transacoes.suspeitas` e roteamento para a DLT (`TransacaoKafkaIntegrationTest`).
