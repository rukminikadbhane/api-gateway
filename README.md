# API Gateway

Single entry point for the e-commerce microservices (Spring Cloud Gateway).

## Tech stack
Java 21, Spring Boot 4, Spring Cloud Gateway (WebFlux), Eureka Client, Maven

## What it does
- Routes `/api/products/**` to `product-service` using Eureka service discovery (`lb://product-service`)
- Global request logging filter (method, path, status, response time)
- Global CORS configuration for browser frontends (localhost:3000 and 4200)

## Architecture
```
Client -> API Gateway (8080) -> Product Service (8082) -> PostgreSQL
                 \-> Eureka Discovery Server (8761)
```

## Ports
| Service | Port |
|---------|------|
| discovery-server | 8761 |
| api-gateway | 8080 |
| product-service | 8082 |

## Run locally
Start in this order: discovery-server, product-service, api-gateway.
Wait 30 to 60 seconds, then open http://localhost:8080/api/products

## Roadmap
JWT validation at the gateway, more routes (auth, orders), rate limiting.