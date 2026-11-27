# PasteBin System Design & Implementation Plan

## Context

You're building a production-grade pastebin service based on a comprehensive system design document. This project serves dual purposes:
1. **Learning**: Master distributed system components (caching, databases, async processing, rate limiting)
2. **Interview Prep**: Build real, production-quality Spring Boot code that demonstrates architectural thinking

This plan follows a **Learn → Design → Build** approach with testing at every phase, allowing you to understand why each component exists before implementing it.

---

## Phase Overview

**Total scope**: 7 phases over multiple sessions
- **Phases 1-3** (This session): Foundation & Core API
- **Phases 4-6** (Next sessions): Advanced components
- **Phase 7**: Polish & Interview Prep

Each phase includes:
- **Learning**: Why this component matters (from the design)
- **Design**: How it fits into the system
- **Build**: Implementation with tests
- **Verification**: How to test it works

---

## Phase 1: Project Setup & Architecture Deep Dive (1.5 hours)

### Learning Objectives
- Understand the pasteBin design document fully (capacity, tradeoffs, real-world scenarios)
- Know why each component exists and how it impacts scalability
- Recognize design tradeoffs and their reliability implications
- Set up containerized environment for reproducible development

### Why This Matters
The design document contains hard-won lessons from real pastebin abuse patterns and scalability challenges (20M reads/day, 1M writes/day). Reading it deeply informs your choices throughout implementation. Using Docker ensures consistent environments and prepares for production deployment.

### Scalability & Reliability Considerations (Learned Here)
- **Capacity math**: 1M pastes/day × 10KB avg = 10GB/day, but only metadata stays in DB (300 bytes) = manageable
- **Read-heavy**: 20M reads/day vs 1M writes (20:1 ratio) means caching is non-optional
- **Availability**: Lazy deletion check + eager TTL sweeper ensures no stale data served
- **Durability**: Metadata in DB (ACID), blobs in object storage (replicated), ensures 90-day retention SLA

### What You'll Do

1. **Read & Understand the Design Deeply**
   - Review `C:\Apps\Claude Code\DSA Prep\src\content\hld\design-pastebin.json`
   - Focus on: Capacity estimation (shows why metadata/body split needed)
   - Study bottlenecks section (see what breaks at scale and how design prevents it)
   - Real-world scenarios (abuse timing, why sync matters for security)
   - Key insight: This is read-heavy (20M reads/day), so caching is critical AND reliability matters (abuse prevention)

2. **Set Up Project Structure & Docker Environment**
   ```
   C:\Users\Gaming\Projects\PasteBin\
   ├── src/main/java/com/pastebin/
   │   ├── api/              # REST controllers
   │   │   └── exception/    # Global error handling (reliability)
   │   ├── service/          # Business logic
   │   ├── domain/           # Domain models
   │   ├── repository/       # Database layer
   │   ├── cache/            # Caching logic
   │   ├── keygeneration/    # Key generation service
   │   ├── abuse/            # Abuse detection (reliability)
   │   ├── scheduler/        # TTL sweeper, monitoring
   │   ├── health/           # Health checks (reliability)
   │   └── config/           # Spring config
   ├── src/test/java/        # JUnit + Mockito + TestContainers tests
   ├── src/main/resources/
   │   ├── application.yml   # Spring config (datasource pooling, timeouts)
   │   ├── application-dev.yml
   │   └── db/migration/     # Flyway migrations
   ├── docker-compose.yml    # PostgreSQL, Redis, PasteBin app
   ├── Dockerfile            # Multi-stage build (scalable, secure)
   ├── pom.xml               # Maven
   └── README.md
   ```

3. **Initialize Spring Boot Project with Reliability Focus**
   - Create Maven project with Spring Boot 3.x
   - Add dependencies: 
     - Spring Data JPA, Redis, PostgreSQL Driver, Flyway
     - Spring Boot Actuator (health checks, metrics)
     - Micrometer (observability, Prometheus metrics)
     - Resilience4j (circuit breaker, retry, timeout patterns)
     - Jackson (serialization, error handling)
   - Set up application.yml with:
     - Database connection pooling (HikariCP, 20-50 connections)
     - Redis connection pool (10-20 connections)
     - Query timeouts (5-30s depending on operation)
     - Request timeouts (10s)

4. **Docker Setup for Scalable Development**
   - Create docker-compose.yml with:
     ```yaml
     services:
       postgres:
         image: postgres:15
         environment:
           POSTGRES_DB: pastebin
           POSTGRES_PASSWORD: dev
         ports:
           - "5432:5432"
         volumes:
           - postgres_data:/var/lib/postgresql/data
         healthcheck:
           test: ["CMD", "pg_isready", "-U", "postgres"]
           interval: 10s
           timeout: 5s
           retries: 5
       
       redis:
         image: redis:7-alpine
         ports:
           - "6379:6379"
         volumes:
           - redis_data:/data
         healthcheck:
           test: ["CMD", "redis-cli", "ping"]
           interval: 10s
           timeout: 5s
           retries: 5
       
       pastebin:
         build: .
         ports:
           - "8080:8080"
         depends_on:
           postgres:
             condition: service_healthy
           redis:
             condition: service_healthy
         environment:
           SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/pastebin
           SPRING_REDIS_HOST: redis
         healthcheck:
           test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
           interval: 30s
           timeout: 10s
           retries: 3
     
     volumes:
       postgres_data:
       redis_data:
     ```
   - Create Dockerfile:
     ```dockerfile
     # Multi-stage: build in JDK, run in slim image (smaller, secure)
     FROM maven:3.8-openjdk-17 AS builder
     WORKDIR /app
     COPY pom.xml .
     RUN mvn dependency:go-offline
     COPY . .
     RUN mvn clean package -DskipTests
     
     FROM openjdk:17-slim
     COPY --from=builder /app/target/*.jar app.jar
     EXPOSE 8080
     ENTRYPOINT ["java", "-jar", "app.jar"]
     ```

### Verification
- [ ] Can explain all 7 components and scalability implications (caching for 20:1 read ratio, batch deletion to prevent table locks, etc.)
- [ ] Can explain reliability patterns (lazy deletion + TTL sweeper, atomic burn-after-reading, abuse scanning)
- [ ] Spring Boot app starts in Docker: `docker-compose up`
- [ ] PostgreSQL and Redis containers run with health checks passing
- [ ] Can access http://localhost:8080/actuator/health (returns UP)

### Deliverable
- Initialized Spring Boot project with Actuator + Resilience4j
- docker-compose.yml with PostgreSQL, Redis, and app service (all healthy)
- Dockerfile with multi-stage build
- application.yml configured for connection pooling and timeouts
- Empty but structured codebase ready for implementation
- Notes on scalability and reliability decisions

---

## Scalability & Reliability Thread (Throughout All Phases)

This plan weaves scalability and reliability considerations throughout each phase rather than treating them as an afterthought. Here's what to watch for:

| Aspect | How It's Addressed |
|--------|-------------------|
| **High Read Volume** (20M/day) | Caching in Phase 5; connection pool sizing in Phase 1 |
| **Storage Growth** (10GB/day) | Metadata/blob split in Phase 2; TTL sweeper in Phase 6 |
| **Concurrent Writes** (50-100/sec peak) | Atomic operations, optimistic locking in Phase 3-4 |
| **Burn-After-Reading Race** | Atomic delete-on-read in Phase 3; transaction isolation |
| **Cache Invalidation** | Invalidate on delete/burn in Phase 5 |
| **Abuse Prevention** | Soft deletes for audit trail in Phase 2; async scanning hook in Phase 6 |
| **Data Loss Prevention** | ACID DB, indexed queries, batch deletes with safety margins |
| **Performance Monitoring** | Actuator metrics in Phase 1; load tests in Phase 7 |

---

## Phase 2: Data Model & Database Layer (1.5 hours)

### Learning Objectives
- Understand storage strategy tradeoff (metadata in DB, bodies in object storage)
- Design a schema that supports efficient queries
- Implement JPA entities and repositories

### Why This Matters
The design document explicitly avoids storing large paste bodies in the database. You'll see why this matters as you query for expired pastes.

### What You'll Build

1. **Define Domain Models** (`src/main/java/com/pastebin/domain/`)
   
   ```java
   // Core entity
   Paste
   - id: UUID (Primary Key)
   - pasteId: String (short code, unique index) [Base62, 8 chars]
   - content: String (only for inline pastes < 2KB, nullable)
   - language: String
   - visibility: Enum [PUBLIC, UNLISTED, PRIVATE]
   - ownerUserId: UUID (nullable, for anonymous pastes)
   - blobKey: String (pointer to object storage, nullable if content inlined)
   - passwordHash: String (nullable)
   - burnAfterReading: boolean
   - viewCount: Long (eventually consistent)
   - createdAt: Instant
   - expiresAt: Instant (nullable, indexed for TTL queries)
   - sizeBytes: Long
   - deleted: boolean (soft delete for audit)
   
   // For modeling object storage references
   PasteBlobReference
   - blobKey: String
   - sizeBytes: Long
   
   // For abuse flagging
   AbuseFlag
   - id: UUID
   - pasteId: UUID (FK)
   - reason: String
   - detector: Enum [REGEX, HASH_MATCH, ML_CLASSIFIER, USER_REPORT]
   - status: Enum [PENDING_REVIEW, CONFIRMED, DISMISSED]
   - createdAt: Instant
   ```

2. **Create JPA Repositories**
   - `PasteRepository` with custom queries:
     - `findByPasteId(String pasteId)` — single paste fetch (hot path)
     - `findByExpiresAtBefore(Instant)` — for TTL sweeper
     - Proper indexing strategy

3. **Write Flyway Database Migrations**
   - V1__initial_schema.sql: Create paste, abuse_flag tables
   - Add indexes on: pasteId (unique), expiresAt (for TTL), ownerUserId

### Code Patterns to Follow
- Use Spring Data JPA with `@Repository`
- Implement `Specification<Paste>` for complex queries
- Use soft deletes (`deleted` flag) for audit trails
- Write basic unit tests for repository layer

### Scalability & Reliability Details (Phase 2)
- **Indexing Strategy**: 
  - pasteId (UNIQUE) for fast single-paste lookups — most common query
  - expiresAt (PARTIAL INDEX where deleted=false) for TTL sweeper efficiency
  - ownerUserId for user's own pastes queries (future feature)
- **Soft Deletes**: Keep metadata for audit trail, simplifies burn-after-reading (flip deleted flag in transaction)
- **ACID Guarantees**: Transactions ensure paste + abuse flag writes don't partially succeed
- **Connection Pooling**: HikariCP defaults (20 connections) sized for 230 reads/sec average

### Verification
- [ ] Can create and retrieve a paste from PostgreSQL
- [ ] TTL query on expiresAt index is efficient (EXPLAIN PLAN shows index usage)
- [ ] Soft-delete logic works (deleted pastes don't appear in queries)
- [ ] Unit tests for repository layer pass
- [ ] Can handle 1000s of concurrent reads (connection pool stress test)
- [ ] Query performance: single-paste lookup < 1ms, TTL query on 1M rows < 5s

### Deliverable
- Flyway migrations creating Paste and AbuseFlag tables with correct indexes
- PasteRepository with 3-4 key query methods
- 5-7 integration tests for database layer
- Performance baseline: single-paste query < 1ms, TTL query < 5s on 1M rows

---

## Phase 3: Core API Layer - Create & Read (2 hours)

### Learning Objectives
- Implement REST endpoints for paste creation and retrieval
- Handle optional parameters (language, TTL, visibility)
- Understand atomic delete-on-read for burn-after-reading

### Why This Matters
The read path (GET /{pasteId}) is visited 20M times per day at scale. You'll see why caching and inlining small pastes matters here.

### What You'll Build

1. **API Models** (`src/main/java/com/pastebin/api/dto/`)
   ```java
   // Request/Response DTOs
   CreatePasteRequest
   - content: String
   - language: String? (optional, defaults to "plaintext")
   - ttlSeconds: Long? (optional, defaults to 90 days for anonymous)
   - burnAfterReading: boolean? (default false)
   - password: String? (optional)
   - visibility: String? (default "UNLISTED")
   
   CreatePasteResponse
   - pasteId: String
   - url: String (base URL + pasteId)
   - expiresAt: Instant (or null if indefinite)
   
   GetPasteResponse
   - content: String
   - language: String
   - createdAt: Instant
   - expiresAt: Instant (or null)
   ```

2. **REST Controllers** (`src/main/java/com/pastebin/api/`)
   ```java
   PasteController
   
   POST /api/v1/pastes
   - Create a new paste
   - Validate: content not empty, size < 50MB
   - Return pasteId and shareable URL
   - Logic:
     * If content < 2KB: inline in Paste entity
     * If content >= 2KB: store in blob storage (S3 simulator for now)
     * Store metadata in database
     * Return pasteId
   
   GET /{pasteId}
   - Fetch and display a paste
   - Check if expired (lazy deletion)
   - If burnAfterReading: atomically delete after reading
   - Return 404 if deleted/expired
   - Logic:
     * Check if paste exists
     * If expired (now > expiresAt): return 404
     * If burnAfterReading: delete atomically within transaction
     * Return content + metadata
   
   GET /api/v1/pastes/{pasteId}/raw
   - Return raw content only (no HTML wrapper)
   - Useful for curl/wget consumption
   ```

3. **Service Layer** (`src/main/java/com/pastebin/service/`)
   ```java
   PasteService
   - createPaste(CreatePasteRequest): CreatePasteResponse
   - retrievePaste(String pasteId): GetPasteResponse
   - deletePaste(String pasteId, String ownerToken)
   - Logic for burn-after-reading atomic delete
   ```

### Key Implementation Details

**Atomic Delete-on-Read Pattern** (Critical for burn-after-reading):
```java
// BAD: Two separate operations (data race)
Paste paste = repository.findByPasteId(id);
repository.delete(paste);  // ← race window here

// GOOD: Atomic operation in one transaction
@Transactional
public GetPasteResponse retrievePaste(String pasteId) {
    Paste paste = repository.findByPasteId(pasteId);
    if (paste.isExpired()) return null; // lazy check
    if (paste.isBurnAfterReading()) {
        paste.setDeleted(true);
        repository.save(paste);  // Both read & delete in same transaction
    }
    return convert(paste);
}
```

### Scalability & Reliability Details (Phase 3)
- **Request Validation**: Reject oversized payloads (> 50MB) early to prevent memory exhaustion
- **Error Handling**: Global exception handler returns consistent 400/404/500 responses
- **Atomic Transactions**: @Transactional ensures burn-after-reading read+delete don't race
- **Lazy TTL Check**: Even if TTL sweeper lags, GET always returns 404 for expired pastes (reliability)
- **Connection Timeout**: DB operations timeout after 10s (prevents hung requests tying up connections)

### Verification
- [ ] POST /api/v1/pastes creates a paste
- [ ] GET /{pasteId} retrieves it
- [ ] GET returns 404 for expired pastes (even before sweeper runs)
- [ ] Burn-after-reading deletes on first read, 404 on second (atomic, no race)
- [ ] Request payload > 50MB is rejected with 400
- [ ] Request timeout triggers 503 if DB hangs
- [ ] Integration tests pass with real PostgreSQL (via TestContainers)
- [ ] Load test: handle 1000 concurrent requests with < 100ms p99 latency

### Deliverable
- PasteController with POST and GET endpoints
- PasteService with core business logic
- 10+ integration/unit tests covering happy path and edge cases
- Working end-to-end: Create paste → retrieve it → verify burn-after-reading

---

## Phase 4: Key Generation Service (45 min)

### Learning Objectives
- Understand unique ID generation at scale
- Learn why pre-allocation matters (reduces contention)
- Implement a production-grade key generation service

### Why This Matters
Unlisted pastes rely on unguessable 8-char codes as access control. If IDs are predictable or collide, security is compromised.

### What You'll Build

1. **Key Generation Service** (`src/main/java/com/pastebin/keygeneration/`)
   ```java
   KeyGenerationService
   - generatePasteId(): String
   - Method 1 (Simple): Generate random Base62 string, check uniqueness
   - Method 2 (Advanced): Pre-allocate blocks of 1000 codes, serve from pool
   
   Base62Encoder utility
   - Encode/decode between Long and Base62 string
   - 62^8 = 218 trillion combinations ≈ impossible to guess
   ```

### Deliverable
- KeyGenerationService with random ID generation
- Tests confirming uniqueness and security
- Note for future: pre-allocation optimization

---

## Phase 5: Redis Caching Layer (1.5 hours)

### Learning Objectives
- Understand cache-aside pattern (most common)
- Learn when to cache and when NOT to cache
- Implement cache invalidation on delete/burn

### Why This Matters
Small pastes viewed repeatedly (the common case) must never touch the DB. This is how the system handles 20M reads/day on modest hardware.

### Scalability & Reliability Details (Phase 5)
- **Cache TTL**: Hot pastes cached 5-10 minutes, reducing DB load from 20M reads/day to ~1M (95% cache hit expected)
- **Cache Consistency**: Invalidate on write/delete to prevent stale reads (critical for reliability)
- **Redis Connection Pool**: 10-20 connections prevent exhaustion; fallback if Redis unavailable
- **Failover**: If Redis down, app still works (slower, but correct) — cache miss doesn't break functionality
- **Memory Efficiency**: Only cache small pastes (< 100KB); large pastes bypass cache (avoid memory exhaustion)

### Deliverable
- Redis integration via Spring Cache
- PasteCacheService with cache-aside pattern
- Tests proving cache hit rates and invalidation

---

## Phase 6: TTL Sweeper & Cleanup (1 hour)

### Learning Objectives
- Understand scheduled background jobs
- Learn two-layer TTL (lazy + eager)
- Implement safe bulk deletion

### Why This Matters
Pastes must be purged after TTL to honor retention promises and reclaim storage. Doing this safely at scale (1M+ deletions per day) requires careful querying.

### Scalability & Reliability Details (Phase 6)
- **Batch Sizing**: 1000 deletes per iteration prevents table locks and GC pauses
- **Read Replica**: Run sweeper against read replica (if available) to avoid contending with live traffic
- **Monitoring**: Log progress (deleted X pastes, next run in 5 min) for visibility
- **Graceful Failure**: If sweeper fails, lazy TTL check still returns 404 (redundancy ensures correctness)
- **Storage Reclamation**: Actual deletion frees space; ensures 90-day retention SLA is honored

### Deliverable
- TTLSweeperService with scheduled cleanup
- Lazy + eager TTL checks working end-to-end
- Tests and monitoring logs

---

## Phase 7: Polish, Scalability Testing & Interview Prep (3+ hours)

### Learning Objectives
- Production-readiness patterns (resilience, monitoring, graceful degradation)
- Scalability validation (load testing, bottleneck identification)
- Reliability verification (failure modes, recovery)
- Interview explanation ready with concrete metrics

### Key Testing Scenarios

1. **Load Test Setup**: Use JMeter or Apache Bench to simulate realistic traffic
   ```
   Scenario 1 (Read-Heavy): 1000 concurrent readers, 10:1 read:write ratio
   - Measure: Requests/sec, latency (p50/p95/p99), cache hit rate
   - Target: > 5000 reads/sec with p99 latency < 500ms
   
   Scenario 2 (Cache Failure): Redis down, 1000 concurrent reads
   - Measure: Fallback to DB works, latency increases but no errors
   - Target: p99 latency < 2s (slower but correct)
   ```

2. **Reliability Testing** (Failure modes & recovery)
   - Database Failover: Kill PostgreSQL, verify graceful error handling
   - Redis Failover: Stop Redis, verify cache misses go to DB
   - Burn-After-Reading Race: 2 simultaneous requests to same paste, verify only 1 succeeds

3. **Documentation for Interviews**
   - Create **ARCHITECTURE.md** explaining design decisions
   - Create **SCALABILITY.md** with concrete metrics
   - Create **RELIABILITY.md** with failure scenario analysis

### Key Metrics to Measure
```
Load Test Results (after optimization):
- Read latency: p50=10ms, p95=50ms, p99=200ms (small cache hits)
- Cache hit rate: 95% (typical for small, shared pastes)
- Max sustained throughput: 5000+ reads/sec
- Database connections: ~15-20 active under 5000 req/sec
```

### Deliverable
- Production-ready Spring Boot application
- Load test report with concrete metrics
- ARCHITECTURE.md, SCALABILITY.md, RELIABILITY.md
- docker-compose.yml with 3 app instances + nginx load balancer
- Interview-ready code and talking points

---

## Technology Stack

| Component | Technology |
|-----------|------------|
| **Language** | Java 17+ |
| **Framework** | Spring Boot 3.x |
| **Database** | PostgreSQL 14+ |
| **Cache** | Redis 7+ |
| **ORM** | Spring Data JPA + Hibernate |
| **Migration** | Flyway |
| **Testing** | JUnit 5, Mockito, TestContainers |
| **Build** | Maven 3.8+ |
| **Container** | Docker + docker-compose |

---

## Key Design Decisions for Code

### 1. Metadata vs Body Storage Split
- **Metadata** (Paste entity): 300 bytes avg → stored in PostgreSQL
- **Body** (content): 2 KB - 1 MB → inlined if < 2KB, else in blob storage
- **Why**: Prevents DB bloat, independent scaling, cheaper storage per GB

### 2. Soft Deletes
- Delete flag instead of hard delete
- Preserves audit trail
- Simplifies burn-after-reading (just flip flag)

### 3. Atomic Delete-on-Read
- Read and delete in same @Transactional method
- Closes race window for burn-after-reading
- Prevents "read twice, delete once" edge case

### 4. Cache-Aside Pattern (Lazy Caching)
- Not cache-through (less control)
- Application checks cache, falls back to DB
- Easier to invalidate and control expiration

### 5. Batch TTL Deletion
- 1000 pastes per batch
- Don't delete all at once (table locks)
- Respects isolation levels

---

## Docker Quick Reference

```bash
# Start entire stack (PostgreSQL + Redis + PasteBin)
docker-compose up -d

# Check health of all services
docker-compose ps
docker logs pastebin_pastebin_1

# Run migrations
docker-compose exec pastebin mvn flyway:migrate

# Access database
docker-compose exec postgres psql -U postgres -d pastebin

# Access Redis
docker-compose exec redis redis-cli

# Scale API to 3 instances
docker-compose up -d --scale pastebin=3

# Stop everything
docker-compose down

# Clean up (remove volumes)
docker-compose down -v
```

---

## Scalability & Reliability Principles (Interview Talking Points)

### Why This Design Scales
1. **Read-Heavy Optimization**: Caching (Redis) handles 95% of 20M reads/day, DB only sees ~1M reads
2. **Metadata/Body Split**: Metadata (300 bytes) stays in DB; bodies (10 KB avg) in object storage, independent scaling
3. **Batch Deletion**: TTL sweeper deletes 1000 at a time, can safely handle 1M deletions/day without table locks
4. **Connection Pooling**: 20-50 connections multiplexed across 1000s concurrent requests
5. **Stateless API**: Multiple instances share cache (Redis) and DB, can scale horizontally

### Why This Design is Reliable
1. **Two-Layer TTL**: Lazy check (immediate 404) + eager sweep (storage cleanup)
2. **Atomic Burn-After-Reading**: Read and delete in single transaction
3. **Soft Deletes**: Keep metadata for audit trail
4. **Graceful Degradation**: Redis down? Fall back to DB (slower, but correct)
5. **Idempotent Operations**: Delete twice, get same result; retries safe

### How to Explain at Interviews
- **Question: "How does it scale to 20M reads/day?"**
  - Answer: "Caching. 95% of reads hit Redis (< 5ms), only 1M reads/day hit the database. This is the same principle as a CDN for static content, except applied to dynamic queries."

- **Question: "What happens if Redis fails?"**
  - Answer: "Graceful degradation. Requests fall back to the database, so we lose the cache hit rate and latency goes up, but correctness is unaffected."

- **Question: "How do you prevent race conditions in burn-after-reading?"**
  - Answer: "Atomic transactions. The read and delete happen in a single database transaction, so they're indivisible."

---

## Success Criteria (End of All Phases)

✓ Create paste: `POST /api/v1/pastes` with optional TTL, burn-after-reading, password
✓ Retrieve paste: `GET /{pasteId}` with lazy TTL check and atomic burn-delete
✓ Delete paste: `DELETE /api/v1/pastes/{pasteId}` with cache invalidation
✓ Caching: Small pastes cached, invalidated on delete, not cached if burn/expired
✓ Scheduled cleanup: Background TTL sweeper runs every 5 min, batch deletes safely
✓ Testing: 30+ tests covering happy path, edge cases, concurrency
✓ Documentation: ARCHITECTURE.md, SCALABILITY.md, RELIABILITY.md
✓ Interview-ready: Can explain all design tradeoffs, scaling, reliability

---

## Next Steps

1. **Phase 1**: Project setup, read design doc deeply, initialize Spring Boot
2. **Phase 2**: Build data model and DB layer
3. **Phase 3**: Implement core API (create/read/delete)
4. **Phase 4**: Key generation service
5. **Phase 5**: Redis caching
6. **Phase 6**: TTL sweeper
7. **Phase 7**: Load testing, documentation, interview prep

**Estimated Total Time**: 8-10 hours across multiple sessions
**Difficulty**: Medium-to-Hard (distributed systems concepts, careful concurrency handling)
**Interview Value**: Very High (covers caching, DB design, concurrency, scalability)
