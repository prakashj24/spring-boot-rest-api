# Spring Boot Production-Grade REST API

## Stack
- Spring Boot 3.5.13
- Spring Security + JWT
- Spring Data JPA
- MySQL
- OpenAPI / Swagger UI
- Resilience4j Retry
- Bucket4j rate limiting
- Docker / Docker Compose
- Unit and integration tests

## Credentials
- username: `admin`
- password: `admin123`

## Features
- CRUD for products
- DTO separation
- Validation
- Global exception handling
- Pagination and filtering
- JWT authentication
- MySQL profiles for dev/prod
- Basic IP-based rate limiting
- Retry on transient DB failures

## Run locally
1. Start MySQL
2. Run the app with dev profile

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Run with Docker
```bash
docker compose up --build
```

## Swagger
- `http://localhost:8080/swagger-ui.html`

## Auth
### Login
POST `/api/auth/login`
```json
{
  "username": "admin",
  "password": "admin123"
}
```

Use the returned bearer token in `Authorization: Bearer <token>`.

## Filtering example
```bash
GET /api/products?page=0&size=5&sort=price,desc&category=electronics&active=true&minPrice=100&maxPrice=1000
```
