# Drone Delivery Management System

A production-quality backend system for managing drone delivery operations, built with Java 17 and Spring Boot.

## Features

- **JWT-based Authentication**: Stateless authentication with role-based access control
- **Role-based Authorization**: Three user types (ADMIN, ENDUSER, DRONE) with specific permissions
- **Real-time Tracking**: Drone heartbeat updates with location tracking and ETA calculations
- **Order Lifecycle Management**: Complete order workflow from creation to delivery
- **Broken Drone Handoff**: Automatic order reassignment when drones fail
- **Geographic Validation**: Haversine-based distance calculations for pickup validation
- **MongoDB Persistence**: NoSQL database with atomic operations for concurrency safety
- **OpenAPI Documentation**: Interactive API documentation with Swagger UI
- **Docker Support**: Containerized deployment with Docker Compose

## Technology Stack

- **Language**: Java 11
- **Framework**: Spring Boot 2.7.18
- **Security**: Spring Security with JWT (HS256)
- **Database**: MongoDB
- **Build Tool**: Maven
- **API Documentation**: OpenAPI 3 / Swagger UI
- **Testing**: JUnit 5, Mockito, Testcontainers
- **Containerization**: Docker & Docker Compose

## Architecture

### Domain Model

- **Users**: All principals (admins, endusers, drones) with type-based authentication
- **Drones**: Operational entities with status (IDLE, DELIVERING, BROKEN) and location tracking
- **Orders**: Delivery jobs with lifecycle states (PENDING, ASSIGNED, IN_TRANSIT, DELIVERED, FAILED, CANCELLED)

### Business Rules

1. **Single Job Per Drone**: A drone can hold at most one order at a time
2. **Cancellation Policy**: Endusers can cancel orders only when PENDING or ASSIGNED
3. **Broken Drone Protocol**:
   - Sets drone status to BROKEN
   - Returns order to PENDING with handoff location
   - Original drone does not auto-reclaim order when fixed
4. **Proximity Validation**: Pickup requires drone within configured radius (default 100m)
5. **FIFO Reservation**: Orders assigned by creation time (oldest first)

## Getting Started

### Prerequisites

- Java 11 or higher
- Maven 3.8+
- Docker & Docker Compose (for containerized deployment)
- MongoDB 7.0+ (if running locally without Docker)

### Quick Start with Docker

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd DroneDeliveryManagement
   ```

2. **Start the application with Docker Compose**
   ```bash
   docker-compose up -d
   ```
   
   This starts:
   - MongoDB on port 27017
   - Application on port 8080
   - Mongo Express (optional) on port 8081 with `--profile dev`

3. **Access the API**
   - API Base URL: http://localhost:8080
   - Swagger UI: http://localhost:8080/swagger-ui.html
   - OpenAPI JSON: http://localhost:8080/v3/api-docs
   - Health Check: http://localhost:8080/actuator/health
   - Mongo Express: http://localhost:8081 (username: admin, password: admin)

4. **Stop the application**
   ```bash
   docker-compose down
   ```

### Local Development Setup

1. **Start MongoDB**
   ```bash
   docker run -d -p 27017:27017 --name mongo mongo:7.0
   ```

2. **Configure environment variables** (optional, defaults provided)
   ```bash
   export MONGO_URI=mongodb://localhost:27017/dronedb
   export JWT_SECRET=your-secret-key-min-256-bits
   export JWT_EXP_MIN=60
   export PICKUP_RADIUS_METERS=100
   export AVG_SPEED_MPS=10
   ```

3. **Build and run the application**
   ```bash
   mvn clean package
   java -jar target/drone-delivery-management-1.0.0.jar
   ```

   Or run directly with Maven:
   ```bash
   mvn spring-boot:run
   ```

## API Usage

### Authentication

All endpoints (except `/auth/login`) require JWT authentication.

**1. Obtain JWT Token**

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"name": "john-doe", "type": "ENDUSER"}'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**2. Use token in subsequent requests**

```bash
curl -X GET http://localhost:8080/orders/{orderId} \
  -H "Authorization: Bearer <your-token>"
```

### Seeded Demo Users

The application seeds the following users on startup (dev mode):

| Name         | Type     | Description           |
|--------------|----------|-----------------------|
| admin        | ADMIN    | Administrator         |
| john-doe     | ENDUSER  | Sample enduser 1      |
| jane-smith   | ENDUSER  | Sample enduser 2      |
| drone-001    | DRONE    | Drone in Riyadh       |
| drone-002    | DRONE    | Drone in Jeddah       |
| drone-003    | DRONE    | Drone in Dammam       |

### API Endpoints Overview

#### Authentication
- `POST /auth/login` - Obtain JWT token

#### Enduser Operations
- `POST /orders` - Create a new delivery order
- `GET /orders/{id}` - Get order details
- `DELETE /orders/{id}` - Cancel order (if PENDING or ASSIGNED)

#### Drone Operations
- `POST /drones/{id}/reserve` - Reserve next available order
- `POST /drones/{id}/pickup` - Mark order picked up (validates location)
- `POST /drones/{id}/delivered` - Mark order delivered
- `POST /drones/{id}/failed` - Mark order failed
- `POST /drones/{id}/broken` - Mark drone broken (releases order)
- `POST /drones/{id}/heartbeat` - Update location and get status
- `GET /drones/{id}/order` - Get current assigned order

#### Admin Operations
- `GET /admin/orders` - List all orders (with filtering/pagination)
- `PUT /admin/orders/{id}` - Update order origin/destination
- `GET /admin/drones` - List all drones (with pagination)
- `POST /admin/drones/{id}/broken` - Mark drone broken
- `POST /admin/drones/{id}/fixed` - Mark drone fixed (IDLE)

### Example Workflow

**1. Enduser creates an order**
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"name": "john-doe", "type": "ENDUSER"}'

# Use token from response
TOKEN="<your-token>"

curl -X POST http://localhost:8080/orders \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "origin": {"lat": 24.7136, "lon": 46.6753},
    "destination": {"lat": 24.7743, "lon": 46.7386}
  }'
```

**2. Drone reserves the order**
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"name": "drone-001", "type": "DRONE"}'

DRONE_TOKEN="<drone-token>"
DRONE_ID="<drone-id-from-seeding>"

curl -X POST http://localhost:8080/drones/$DRONE_ID/reserve \
  -H "Authorization: Bearer $DRONE_TOKEN"
```

**3. Drone picks up the order**
```bash
curl -X POST http://localhost:8080/drones/$DRONE_ID/pickup \
  -H "Authorization: Bearer $DRONE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"latitude": 24.7136, "longitude": 46.6753}'
```

**4. Drone sends heartbeat updates**
```bash
curl -X POST http://localhost:8080/drones/$DRONE_ID/heartbeat \
  -H "Authorization: Bearer $DRONE_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"latitude": 24.7400, "longitude": 46.6900}'
```

**5. Drone delivers the order**
```bash
curl -X POST http://localhost:8080/drones/$DRONE_ID/delivered \
  -H "Authorization: Bearer $DRONE_TOKEN"
```

## Configuration

### Environment Variables

| Variable              | Default                              | Description                           |
|-----------------------|--------------------------------------|---------------------------------------|
| SERVER_PORT           | 8080                                 | Application HTTP port                 |
| MONGO_URI             | mongodb://localhost:27017/dronedb    | MongoDB connection string             |
| JWT_SECRET            | default-secret-key...                | JWT signing secret (256+ bits)        |
| JWT_EXP_MIN           | 60                                   | JWT token expiration (minutes)        |
| PICKUP_RADIUS_METERS  | 100                                  | Pickup proximity validation (meters)  |
| AVG_SPEED_MPS         | 10                                   | Average drone speed for ETA (m/s)     |
| SPRING_PROFILES_ACTIVE| dev                                  | Spring profile (dev/test/prod)        |

### Spring Profiles

- **dev**: Development mode with data seeding and detailed logging
- **test**: Testing mode (disables seeding, used by integration tests)
- **prod**: Production mode with optimized settings

## Testing

### Run Unit Tests
```bash
mvn test
```

### Run Integration Tests
```bash
mvn verify
```

### Run Tests with Coverage
```bash
mvn clean verify jacoco:report
```

Coverage report available at: `target/site/jacoco/index.html`

**Coverage Target**: >80% for service layer

## Data Model

### Order States

```
PENDING → ASSIGNED → IN_TRANSIT → DELIVERED
                              ↓
                          FAILED

PENDING/ASSIGNED → CANCELLED (by enduser)
ASSIGNED/IN_TRANSIT → PENDING (on drone broken, with handoff location)
```

### Drone States

```
IDLE → DELIVERING → IDLE (on order completion)
  ↓                    ↑
BROKEN ──────────────┘ (admin marks fixed)
```

## Project Structure

```
src/main/java/com/company/drone/
├── config/              # Spring configuration (Security, JWT, OpenAPI, Seeding)
├── controller/          # REST controllers (Auth, Order, Drone, Admin)
├── dto/                 # Data Transfer Objects (request/response)
├── exception/           # Custom exceptions and global handler
├── mapper/              # Entity-DTO mappers
├── model/
│   ├── embedded/        # Embedded documents (LatLon, HistoryEntry)
│   ├── entity/          # MongoDB entities (User, Drone, Order)
│   └── enums/           # Enumerations (UserType, DroneStatus, OrderStatus)
├── repository/          # Spring Data MongoDB repositories
├── security/            # JWT service and authentication
└── service/             # Business logic services
    ├── impl/            # Service implementations
    └── util/            # Utility classes (LocationUtils)
```

## Security Considerations

### Production Deployment

1. **Change JWT Secret**: Use a strong random key (256+ bits)
   ```bash
   export JWT_SECRET=$(openssl rand -base64 32)
   ```

2. **Use HTTPS**: Configure TLS/SSL certificates

3. **Enable CORS**: Configure allowed origins in SecurityConfig

4. **Rate Limiting**: Implement rate limiting for auth endpoints

5. **MongoDB Authentication**: Enable MongoDB authentication
   ```bash
   MONGO_URI=mongodb://user:pass@mongo:27017/dronedb?authSource=admin
   ```

6. **Environment Isolation**: Use separate databases per environment

## Monitoring and Observability

### Health Checks
- Endpoint: `/actuator/health`
- Includes: MongoDB connectivity, disk space, custom checks

### Metrics
- Endpoint: `/actuator/metrics`
- Metrics: HTTP requests, JVM stats, custom business metrics

### Logging
- Format: Structured JSON logs (production)
- Levels: Configurable per package
- Correlation: Request traceId in logs and error responses

## Troubleshooting

### Application won't start

**MongoDB connection error**
```
Check MongoDB is running: docker ps
Check connection string: echo $MONGO_URI
Check network: docker network ls
```

**Port already in use**
```
Change port: export SERVER_PORT=8081
Or stop conflicting service: netstat -ano | findstr :8080
```

### JWT Token Invalid

**Token expired**
- Tokens expire after JWT_EXP_MIN minutes (default 60)
- Obtain a new token via `/auth/login`

**Invalid signature**
- JWT_SECRET must match between token generation and validation
- Restart application if secret was changed

### Drone cannot pickup order

**Validation Error: PICKUP_TOO_FAR**
- Drone must be within PICKUP_RADIUS_METERS of origin/handoff location
- Check drone coordinates in pickup request
- Verify order's origin or handoffLocation coordinates

## License

This project is created for the Penny Software Arabia technical assessment.

## Contact

For questions or support, please contact the development team at support@dronedelivery.example.com

---

**Built with ❤️ using Spring Boot and MongoDB**
