
# RetailOps – Shipment Service

## Overview

Retail Shipment Service is a reactive microservice responsible for managing shipment tracking, shipment status, carrier information and delivery operations within the RetailOps enterprise platform.

The service integrates with Retail Order Service to validate order information and verify customer ownership.

It also provides shipment-related information to the RetailOps Agentic AI Customer Support application.

## Key Features

- Shipment creation
- Shipment retrieval by order ID
- Shipment retrieval by shipment ID
- Shipment status management
- Carrier and tracking information
- Estimated delivery dates
- Actual delivery dates
- Shipment delay management
- Order Service integration
- Optimistic locking
- JWT authentication
- Customer ownership verification
- Reactive PostgreSQL connectivity
- Swagger API documentation

## Technology Stack

| Component | Technology |
|---|---|
| Programming Language | Java 21 |
| Application Framework | Spring Boot |
| Reactive Framework | Spring WebFlux |
| Database Connectivity | Spring Data R2DBC |
| Database | PostgreSQL |
| Inter-service Communication | WebClient |
| Security | Spring Security |
| Authentication | JWT, RS256 |
| API Documentation | OpenAPI, Swagger |
| Build Tool | Maven |

## System Architecture

```mermaid
flowchart TD
    AI["Agentic AI Customer Support"]
    STAFF["Fulfillment Application"]

    AI -->|Shipment Enquiry + JWT| SHIPMENT
    STAFF -->|Shipment Operations| SHIPMENT

    SHIPMENT["Retail Shipment Service"]
    SHIPMENT --> SECURITY["Authentication and Authorization"]
    SECURITY --> SERVICE["Shipment Business Service"]

    SERVICE --> REPO["Reactive Shipment Repository"]
    REPO --> DB[("Shipment PostgreSQL Database")]

    SERVICE --> CLIENT["Order Service WebClient"]
    CLIENT -->|Order Validation / Ownership| ORDER["Retail Order Service"]
```

## API Endpoints

Base URL:

```text
http://localhost:8082
```

| ID | Method | Endpoint | Description |
|---|---|---|---|
| S1 | GET | /api/v1/shipments/orders/{orderId} | Retrieve shipment by order ID |
| S2 | GET | /api/v1/shipments/{shipmentId} | Retrieve shipment by shipment ID |
| S3 | POST | /api/v1/shipments | Create shipment |
| S4 | PATCH | /api/v1/shipments/{shipmentId}/status | Update shipment status |

## Database Design

The service maintains a dedicated PostgreSQL database.

### Shipments Table

| Column | Description |
|---|---|
| shipment_id | Unique shipment identifier |
| order_id | External order reference |
| carrier | Shipping carrier |
| tracking_number | Shipment tracking reference |
| shipment_status | Current shipment status |
| shipped_date | Shipment dispatch date |
| estimated_delivery | Estimated delivery date |
| delivered_date | Actual delivery date |
| delay_reason | Reason for shipment delay |
| version | Optimistic locking version |
| created_at | Creation timestamp |
| updated_at | Last modification timestamp |

The order ID is an external reference to an order managed by Retail Order Service. No cross-database foreign key is used.

## Shipment Lifecycle

The following diagram illustrates a typical shipment lifecycle.

```mermaid
flowchart TD
    LABEL["LABEL_CREATED"]
    TRANSIT["IN_TRANSIT"]
    DELAYED["DELAYED"]
    OUT["OUT_FOR_DELIVERY"]
    DELIVERED["DELIVERED"]

    LABEL --> TRANSIT
    TRANSIT --> OUT
    TRANSIT --> DELAYED
    DELAYED --> TRANSIT
    OUT --> DELIVERED
```

Actual permitted transitions are enforced by the service business rules.

## Business Rules

- A shipment belongs to an existing order.
- An order can have at most one shipment in the MVP.
- Shipment creation validates the order through Retail Order Service.
- The order must be in the required fulfillment status.
- Duplicate shipments are rejected.
- Carrier and tracking-number combinations must be unique.
- Delayed shipments require a delay reason.
- Delivered shipments require an actual delivery date.
- Shipment and delivery timestamps are managed by the server.
- Version-based updates prevent conflicting modifications.
- Customer-scoped shipment enquiries require order ownership verification.

## Example API Request

```http
GET /api/v1/shipments/orders/ORD-1001
Authorization: Bearer <access_token>
```

Illustrative response:

```json
{
    "shipmentId": "SHP-1001",
    "orderId": "ORD-1001",
    "carrier": "UPS",
    "trackingNumber": "DEMO-TRACK-001",
    "shipmentStatus": "IN_TRANSIT",
    "shippedDate": "2026-12-11T18:00:00Z",
    "estimatedDelivery": "2026-12-17",
    "deliveredDate": null,
    "delayReason": null,
    "version": 0
}
```

## Authentication and Authorization

The service validates JWTs issued by Retail Auth Service.

For customer-scoped shipment enquiries, the service verifies order ownership through Retail Order Service.

The authenticated customer's JWT is forwarded during relevant inter-service requests.

Shipment creation and status management are restricted to authorized operational roles according to the configured security policies.

## Project Structure

```text
src/
└── main/
    ├── java/
    │   └── com/retailops/retail_shipment_service/
    │       ├── clients/
    │       ├── controllers/
    │       ├── dtos/
    │       │   ├── requests/
    │       │   └── responses/
    │       ├── entities/
    │       ├── exceptions/
    │       ├── mappers/
    │       ├── repositories/
    │       ├── services/
    │       └── security/
    └── resources/
        └── application.properties
```

## Getting Started

### Prerequisites

- Java 21 or the Java version specified in pom.xml
- Maven
- PostgreSQL
- Running Retail Order Service
- Retail Auth Service RSA public key

### Clone Repository

```bash
git clone https://github.com/MalathiBoggavarapu/retail-shipment-service.git

cd retail-shipment-service
```

### Configure Application

Example database configuration:

```properties
spring.application.name=retail-shipment-service
server.port=8082

spring.r2dbc.url=${DB_URL}
spring.r2dbc.username=${DB_USERNAME}
spring.r2dbc.password=${DB_PASSWORD}
```

Configure the Retail Order Service URL:

```text
http://localhost:8081
```

Configure the JWT public key according to the existing service security configuration.

Create the required shipment table and load development test data.

### Run Application

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux or macOS:

```bash
./mvnw spring-boot:run
```

### API Documentation

```text
http://localhost:8082/swagger-ui.html
```

## Integration with Agentic AI

The shipment service provides real-time information to the RetailOps AI Customer Support Agent.

Supported customer enquiries include:

- Where is my shipment?
- When will my order arrive?
- Why is my shipment delayed?
- What is my tracking number?
- Which carrier is delivering my order?
- Has my shipment been delivered?
- When was my order delivered?

The AI agent retrieves actual shipment information rather than generating unsupported delivery details.

## Future Enhancements

- External shipping carrier integration
- Real-time carrier tracking
- Shipment notifications
- Multiple shipments per order
- Event-driven shipment updates
- Automated order status synchronization
- Retry and circuit breaker mechanisms
- Distributed tracing
- Docker and cloud deployment

## Project Status

Functional MVP completed for local development and integration with the RetailOps Agentic AI application.

## Author

Malathi Boggavarapu

Enterprise Software Engineering | Solution Architecture | Agentic AI | Cloud Computing

GitHub: https://github.com/MalathiBoggavarapu
