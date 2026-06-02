# Spring Boot REST API Learning Document

## Overview

This project is a production-style Spring Boot REST API that demonstrates:

- Layered architecture (controller, service, repository, entity)
- JWT authentication and role-based access
- Request validation and global exception handling
- Product CRUD with filtering and pagination
- OpenAPI/Swagger documentation
- Basic Bucket4j rate limiting
- Retry behavior for transient DB failures

## Stack and Dependencies

Core dependencies include:

- Spring Boot 3.5.13
- spring-boot-starter-web
- spring-boot-starter-data-jpa
- spring-boot-starter-security
- spring-boot-starter-validation
- springdoc-openapi-starter-webmvc-ui
- jjwt (JWT token creation and validation)
- resilience4j-spring-boot3
- bucket4j_jdk17-core
- mysql-connector-j

## Layer-by-Layer Explanation

## 1. Entity Layer

### Product Entity

Purpose:
- Maps product data to the `products` table.
- Uses DB-generated IDs.
- Stores created/updated timestamps automatically.

Code snippet:

```java
@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String sku;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
```

Notes:
- `GenerationType.IDENTITY` means auto-increment style ID generation from DB.
- `sku` is unique at database level.

### AppUser Entity

Purpose:
- Stores users used for authentication.
- Stores roles in an element collection table.

Code snippet:

```java
@Entity
@Table(name = "app_users")
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "app_user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role", nullable = false)
    private Set<String> roles = new HashSet<>();
}
```

## 2. Repository Layer

Purpose:
- Provides database operations without manual SQL for standard CRUD.
- Uses Spring Data JPA method naming conventions.

Code snippet:

```java
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    Optional<Product> findBySku(String sku);
    boolean existsBySku(String sku);
}
```

Notes:
- `JpaSpecificationExecutor` is used for dynamic filters.

## 3. DTO Layer

Purpose:
- Defines API request and response payloads.
- Applies validation at API boundary.

Code snippet:

```java
public record CreateProductRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String sku,
        @NotBlank @Size(max = 60) String category,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal price,
        @NotNull @Min(0) Integer quantity,
        @NotNull Boolean active
) {}
```

Notes:
- Validation failures are caught by the global exception handler and returned as structured API errors.

## 4. Service Layer

Purpose:
- Contains business logic.
- Coordinates checks and persistence.
- Maps entities to response DTOs.

Code snippet:

```java
@Retry(name = "productDbRetry")
public ProductResponse create(CreateProductRequest request) {
    if (productRepository.existsBySku(request.sku())) {
        throw new DuplicateResourceException("Product with sku already exists: " + request.sku());
    }

    Product product = Product.builder()
            .name(request.name())
            .sku(request.sku())
            .category(request.category())
            .price(request.price())
            .quantity(request.quantity())
            .active(request.active())
            .build();

    Product saved = productRepository.save(product);
    return map(saved);
}
```

Notes:
- Uses Resilience4j retry for selected DB operations.

## 5. Controller Layer

Purpose:
- Exposes REST endpoints.
- Delegates to service layer.
- Defines HTTP status and request mapping.

Code snippet:

```java
@PostMapping
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
}
```

Notes:
- `@PreAuthorize` enforces role checks.
- `@Valid` triggers DTO validation automatically.

## 6. Security Layer

### SecurityConfig

Purpose:
- Configures stateless security model with JWT.
- Allows auth and Swagger endpoints publicly.
- Adds custom filters.

Code snippet:

```java
return http
        .csrf(csrf -> csrf.disable())
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health")
                .permitAll()
                .anyRequest().authenticated())
        .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
        .build();
```

### JWT Service

Purpose:
- Creates and validates JWT tokens.
- Extracts username and roles.

Code snippet:

```java
return Jwts.builder()
        .subject(authentication.getName())
        .claim("roles", roles)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusSeconds(expirationSeconds)))
        .signWith(secretKey)
        .compact();
```

## 7. Rate Limiting

Purpose:
- Applies basic IP-based limit using Bucket4j.

Code snippet:

```java
String key = resolveKey(request);
Bucket bucket = buckets.computeIfAbsent(key, this::newBucket);

if (bucket.tryConsume(1)) {
    filterChain.doFilter(request, response);
    return;
}
response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
```

Notes:
- Current implementation is in-memory, so limits are per instance, not distributed.

## 8. Exception Handling

Purpose:
- Centralizes API error responses.
- Converts common exceptions into proper HTTP status codes.

Code snippet:

```java
@ExceptionHandler(MethodArgumentNotValidException.class)
public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
    Map<String, String> errors = new HashMap<>();
    for (FieldError error : ex.getBindingResult().getFieldErrors()) {
        errors.put(error.getField(), error.getDefaultMessage());
    }
    return build(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
}
```

## 9. Bootstrapping (Seed User)

Purpose:
- Creates default admin user at startup if missing.

Code snippet:

```java
if (appUserRepository.findByUsername("admin").isEmpty()) {
    AppUser admin = AppUser.builder()
            .username("admin")
            .password(passwordEncoder.encode("admin123"))
            .roles(Set.of("ROLE_ADMIN"))
            .build();
    appUserRepository.save(admin);
}
```

## Request Flow (Simple Mental Model)

1. Client logs in at `/api/auth/login`.
2. App authenticates credentials and returns JWT.
3. Client calls protected endpoints with `Authorization: Bearer <token>`.
4. JWT filter validates token and sets user in security context.
5. Controller accepts request, validates input, and calls service.
6. Service applies business rules and repository operations.
7. Errors are converted by global exception handler to structured JSON.

## What This Project Teaches Well 

- Practical layered architecture in Spring Boot.                     
- Secure stateless APIs with JWT.
- Clean request/response contracts using records.
- Validation + centralized error handling.
- Production-adjacent concerns (rate limiting, retries, actuator, OpenAPI).

 