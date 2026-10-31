# API Gateway

Single entry point for the e-commerce microservices (Spring Cloud Gateway).

## Tech stack
Java 21, Spring Boot 4, Spring Cloud Gateway (WebFlux), Eureka Client, jjwt, Maven

## What it does
- Routes `/api/products/**` to `product-service` using Eureka service discovery (`lb://product-service`)
- Routes `/api/auth/**` to `auth-service` (`lb://auth-service`)
- Validates JWT tokens on write requests and enforces the ADMIN role for product changes
- Global request logging filter (method, path, status, response time)
- Global CORS configuration for browser frontends (localhost:3000 and 4200)

## Architecture
```
Client -> API Gateway (8080) -> Auth Service (8081)    -> PostgreSQL (auth_db)
                             -> Product Service (8082) -> PostgreSQL (product_db)
                 \-> Eureka Discovery Server (8761)
```

## Ports
| Service | Port |
|---------|------|
| discovery-server | 8761 |
| api-gateway | 8080 |
| auth-service | 8081 |
| product-service | 8082 |

## Security (JWT)
The gateway verifies the JWT on write requests and forwards the user identity to the services.

| Request | Rule | Result |
|---|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | Public | Routed to auth-service |
| `GET /api/products/**` | Public | Routed to product-service |
| `POST`, `PUT`, `DELETE /api/products/**` | Valid `Authorization: Bearer <token>` and role `ADMIN` | 401 if the token is missing or invalid, 403 if the user is not ADMIN |

- `OPTIONS` requests (CORS preflight) are always allowed.
- `X-User-Email` and `X-User-Role` headers sent by clients are removed. The gateway sets them itself after verifying the token.
- The token secret comes from the `JWT_SECRET` environment variable. It must be the same value as in auth-service. No secrets are stored in the repository.

## Run locally
Start in this order: discovery-server, auth-service, product-service, api-gateway.

For the gateway:
```
set JWT_SECRET=<base64 secret, same as auth-service>
mvnw.cmd spring-boot:run
```
Wait 30 to 60 seconds, then open http://localhost:8080/api/products

## Quick test (PowerShell)
```
# Login as a user and get a token
$token = (Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"email":"<email>","password":"<password>"}').token

# Create a product (needs an ADMIN token)
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/products -Headers @{Authorization="Bearer $token"} -ContentType "application/json" -Body '{"name":"Phone","description":"demo","price":100,"stockQuantity":5,"category":"Mobiles"}'
```

## Roadmap
Order-service routes, rate limiting, distributed tracing, Docker and CI.