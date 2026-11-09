# Spring boot run command using terminal

```
export $(xargs < .env) && ./mvnw spring-boot:run
```
# All java code in plain txt file
```
find src/main/java -type f -name "*.java" -exec sh -c 'echo "=== {} ===" && cat "{}" && echo -e "\n\n"' \; > all_code.txt
```

```
[Current] Validation (@Valid)
│
▼
[Next] Authentication & Security (BCrypt + JWT + Role-based Access)
│
▼
1. Core Business Engine (Borrow & Return Workflow)
   │
   ▼
2. Fine & Penalty Management (Cron Jobs / Schedulers)
   │
   ▼
3. Digital Assets (AWS S3 Integration for Book Covers / PDFs)
   │
   ▼
4. Performance & Scalability (Pagination, Filtering, Indexing)
   │
   ▼
5. Notifications (Email / Async Queue)
   │
   ▼
6. Deployment & Dockerization
```
---
### Headline
```
Designed a high-throughput digital library architecture with S3 pre-signed chunked uploads, distributed CDN caching, and idempotent payment webhook reconciliation
```
or
```
Architected a high-concurrency Digital Library System using Spring Boot 3, PostgreSQL, and AWS S3 with optimistic locking to prevent race conditions during peak book allocations; integrated direct-to-cloud presigned CDN uploads and idempotent webhook payment reconciliation, reducing server memory footprint by 85%.
```