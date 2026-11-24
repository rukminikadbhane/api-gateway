# API Gateway

Single entry point for the e-commerce microservices (Spring Cloud Gateway).

## Tech stack
Java 21, Spring Boot 4, Spring Cloud Gateway (WebFlux), Eureka Client, jjwt, Maven

## What it does
- Routes `/api/products/**` to `product-service` using Eureka service discovery (`lb://product-service`)
- Routes `/api/auth/**` to `auth-service` (`lb://auth-service`)
- Routes `/api/orders/**` to `order-service` (`lb://order-service`)
- Validates JWT tokens: product writes need the ADMIN role, all order requests need a logged-in user
- Passes the verified user identity to the services in `X-User-Email` and `X-User-Role` headers
- Global request logging filter (method, path, status, response time)
- Global CORS configuration for browser frontends (localhost:3000 and 4200)

## Architecture
```
Client -> API Gateway (8080) -> Auth Service (8081)    -> PostgreSQL (auth_db)
                             -> Product Service (8082) -> PostgreSQL (product_db)
                             -> Order Service (8083)   -> PostgreSQL (order_db)
                 \-> Eureka Discovery Server (8761)

Order Service -> Product Service (Feign, via Eureka) to read products and reduce or restore stock
```

## Ports
| Service | Port |
|---------|------|
| discovery-server | 8761 |
| api-gateway | 8080 |
| auth-service | 8081 |
| product-service | 8082 |
| order-service | 8083 |

## Routes
| Path | Goes to |
|---|---|
| `/api/auth/**` | auth-service |
| `/api/products/**` | product-service |
| `/api/orders/**` | order-service |

## Security (JWT)
The gateway verifies the JWT and forwards the user identity to the services.

| Request | Rule | Result |
|---|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Public | Routed to auth-service |
| `GET /api/products/**` | Public | Routed to product-service |
| `POST`, `PUT`, `DELETE /api/products/**` | Valid `Authorization: Bearer <token>` and role `ADMIN` | 401 if the token is missing or invalid, 403 if the user is not ADMIN |
| Any method on `/api/orders/**` | Valid `Authorization: Bearer <token>` (any role) | 401 if the token is missing or invalid |

- `OPTIONS` requests (CORS preflight) are always allowed.
- `X-User-Email` and `X-User-Role` headers sent by clients are removed. The gateway sets them itself after verifying the token, so a client cannot fake its identity.
- The token secret comes from the `JWT_SECRET` environment variable. It must be the same value as in auth-service. No secrets are stored in the repository.
- Each user can only see and cancel their own orders (order-service filters by the email from the token).

## Run locally
Start in this order: PostgreSQL, discovery-server, auth-service, product-service, order-service, api-gateway.

For the gateway:
```
set JWT_SECRET=<base64 secret, same as auth-service>
mvnw.cmd spring-boot:run
```
Wait 30 to 60 seconds for Eureka, then open http://localhost:8080/api/products

## Quick test (PowerShell)
```
# Login and get a token
$token = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"email":"<email>","password":"<password>"}').token

# Create a product (needs an ADMIN token)
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/products -Headers @{Authorization="Bearer $token"} -ContentType "application/json" -Body '{"name":"Phone","description":"demo","price":100,"stockQuantity":5,"category":"Mobiles"}'

# Place an order (any logged-in user)
curl.exe -i -X POST http://localhost:8080/api/orders -H "Authorization: Bearer $token" -H "Content-Type: application/json" -d "{\"items\":[{\"productId\":1,\"quantity\":1}]}"

# My orders, and cancel one
curl.exe http://localhost:8080/api/orders -H "Authorization: Bearer $token"
curl.exe -X POST http://localhost:8080/api/orders/1/cancel -H "Authorization: Bearer $token"
```
Replace `<email>`, `<password>` and the product id with real values.

## Known limitation
Services trust the `X-User-Email` header, so they must only be reachable through the gateway. Direct access to a service port skips JWT verification. Network-level restriction comes with the Docker setup.

## Roadmap
Kafka events, payment and notification services, rate limiting, distributed tracing, Docker and CI.