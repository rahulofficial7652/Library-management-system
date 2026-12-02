
# 🚀 Library Management System — Performance & Code Optimization Guide

This document is based on a thorough review of the current codebase (`Controllers`, `Services`, `Security`, `Repositories`, and `Models`). The goal is to reduce API response times (currently ranging from 2s to 7s) down to **<100ms** and make the application production-ready.

---

## 📊 Executive Summary (Root Causes)

1. **Redundant Database Calls on Every Request** (Not utilizing Stateless JWT properly)
2. **N+1 Query Problems** (in `getAllBooks` and `myBooks` endpoints)
3. **Missing Database Indexes** (on frequently queried columns and foreign keys)
4. **Suboptimal Transaction & Connection Pool Configuration** (`OSIV` and HikariCP)
5. **Minor Functional Bugs & Unused Code** (`createdAt: null`, missing `@Transactional`, unused beans)

---

## 🔥 Priority 1: High Impact (Reduce Latency by 50%–70%)

### 1.1 Remove Database Call from `JwtAuthFilter` (True Stateless Auth)
* **Problem:** Currently, on every authenticated request, `JwtAuthFilter` queries the database via `userDetailsService.loadUserByUsername(userEmail)`. Then, the service layer (e.g., `BorrowService`) queries `userRepository.findByEmail()` a second time. When connected to a remote/cloud database, this adds **500ms–1.5s** of unnecessary network latency per request.
* **Solution:** Since the JWT already contains the `subject` (email) and `role` claim—and is cryptographically verified—you do not need to hit the database inside the filter. Extract the email and role directly from the token claims.

**Fix in `JwtServices.java`:**
```java
public String extractRole(String token) {
    return extractClaim(token, claims -> claims.get("role", String.class));
}

// Change visibility from private to public
public boolean isTokenExpired(String token) {
    return extractClaim(token, Claims::getExpiration).before(new Date());
}
```

**Fix in `JwtAuthFilter.java`:**
```java
if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
    if (!jwtService.isTokenExpired(jwt)) {
        String role = jwtService.extractRole(jwt);
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));

        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                userEmail,
                null,
                authorities
        );
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }
}
```
- [ ] Add `extractRole` and make `isTokenExpired` public in `JwtServices.java`.
- [ ] Remove `CustomUserDetailsService` database lookup from `JwtAuthFilter.java`.

---

### 1.2 Fix N+1 Query Problem in `myBooks` API
* **Problem:** In `BorrowService.myAllBorrowBook()`, `findByUserIdOrderByIssuedAtDesc()` fetches borrow records, where `book` is marked `FetchType.LAZY`. When `.map(record -> mapToDTO(record, record.getBook().getAvailableCopies()))` runs, Hibernate executes **1 query for the records + N separate queries for each book**.
* **Solution:** Use `JOIN FETCH` to load the `Book` entity in a single SQL query.

**Fix in `BookBorrowRecordRepository.java`:**
```java
@Query("SELECT r FROM BookBorrowRecord r JOIN FETCH r.book WHERE r.user.id = :userId ORDER BY r.issuedAt DESC")
List<BookBorrowRecord> findByUserIdWithBooks(@Param("userId") UUID userId);
```
*(Update `BorrowService.myAllBorrowBook()` to call `findByUserIdWithBooks(user.getId())`.)*
- [ ] Add `JOIN FETCH` query to `BookBorrowRecordRepository.java`.
- [ ] Update `BorrowService.java` to use the new repository method.

---

### 1.3 Fix N+1 Query Problem in `getAllBooks` API
* **Problem:** In `Books.java`, `category` is configured with `FetchType.LAZY`. Inside `BookServices.getAllBooks()`, calling `book.getCategory().getName()` triggers an extra `SELECT` query on `book_categories` for every single book returned.
* **Solution:** Use `@EntityGraph` on the repository method to fetch categories eagerly in one query.

**Fix in `BookRepository.java`:**
```java
@EntityGraph(attributePaths = {"category"})
List<Books> findByIsDeletedFalse();
```
- [ ] Add `@EntityGraph(attributePaths = {"category"})` to `BookRepository.java`.

---

### 1.4 Optimize Connection Pool & Disable OSIV in `application.properties`
* **Problem:** By default, `spring.jpa.open-in-view=true` keeps the database connection open throughout the entire HTTP request lifecycle, causing connection starvation under load.
* **Solution:** Disable OSIV and tune HikariCP and Hibernate batching in `application.properties`:

```properties
# Prevent holding DB connections during the entire HTTP request lifecycle
spring.jpa.open-in-view=false

# Hikari Connection Pool Tuning
spring.hikari.maximum-pool-size=10
spring.hikari.minimum-idle=5
spring.hikari.idle-timeout=300000
spring.hikari.max-lifetime=1200000
spring.hikari.connection-timeout=20000

# Hibernate Batching
spring.jpa.properties.hibernate.jdbc.batch_size=20
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
```
- [ ] Add OSIV, HikariCP, and Hibernate batching properties to `application.properties`.

---

## ⚡ Priority 2: Database & Query Optimization

### 2.1 Add Database Indexes to Entities
* **Problem:** Frequently filtered columns (`is_deleted`, `status`, `book_title`, `author_name`, and foreign keys) lack explicit database indexes, leading to full table scans as data grows.
* **Solution:** Add `@Index` definitions inside the `@Table` annotation of your entities:

1. **`Books.java`:**
   ```java
   @Table(name = "books", indexes = {
       @Index(name = "idx_book_title_author", columnList = "bookTitle, authorName"),
       @Index(name = "idx_book_is_deleted", columnList = "is_deleted"),
       @Index(name = "idx_book_category", columnList = "category_id")
   })
   ```
2. **`BookBorrowRecord.java`:**
   ```java
   @Table(name = "book_borrow_records", indexes = {
       @Index(name = "idx_borrow_user_status", columnList = "user_id, status"),
       @Index(name = "idx_borrow_user_book_status", columnList = "user_id, book_id, status")
   })
   ```
3. **`Categories.java`:**
   ```java
   @Table(name = "Book_Categories", indexes = {
       @Index(name = "idx_category_name_deleted", columnList = "name, isDeleted")
   })
   ```
- [ ] Add indexes to `Books.java`, `BookBorrowRecord.java`, and `Categories.java`.

---

### 2.2 Add Pagination to `getAllBooks()`
* **Problem:** `BookServices.getAllBooks()` loads all active books into memory at once. As the catalog grows, this will cause high memory usage and slow JSON serialization.
* **Solution:** Use Spring Data's `Pageable` interface.

**Fix in `BookRepository.java`:**
```java
@EntityGraph(attributePaths = {"category"})
Page<Books> findByIsDeletedFalse(Pageable pageable);
```

**Fix in `BooksController.java`:**
```java
@GetMapping("/getAllBooks")
public ResponseEntity<Page<BookResponseDTO>> getAllBookController(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size) {
    return ResponseEntity.ok(bookServices.getAllBooks(PageRequest.of(page, size)));
}
```
- [ ] Implement pagination in `BookRepository`, `BookServices`, and `BooksController`.

---

## 🛠️ Priority 3: Bug Fixes, Cleanup & Infrastructure

### 3.1 Fix `createdAt: null` in `addBook` and `addCategory` Responses
* **Problem:** Calling `repository.save(entity)` followed immediately by DTO mapping returns `"createdAt": null` because Hibernate delays flushing the `INSERT` statement (and populating `@CreationTimestamp`) until the transaction commits.
* **Solution:** Use `saveAndFlush()` when creating new records:
```java
Books saveBook = bookRepository.saveAndFlush(book);
```
- [ ] Replace `save()` with `saveAndFlush()` in `BookServices.addBook()` and `CategoriesServices.addCategory()`.

---

### 3.2 Ensure `@Transactional` on Write Methods
* **Problem:** `BookServices` is annotated with `@Transactional(readOnly = true)` at the class level, so write methods like `confirmUpload()` must explicitly override it.
* **Solution:**
```java
@Transactional
public BookResponseDTO confirmUpload(UUID bookId, String s3Key) { ... }
```
- [ ] Verify `@Transactional` is present on `BookServices.confirmUpload()`.

---

### 3.3 Remove Unused Dependencies & Duplicate Annotations
* **`BookServices.java`:** Remove unused `private final UserRepository userRepository;`.
* **`S3Config.java`:** Remove the `S3Client` bean if you are only using `S3Presigner` (keep it only if you plan to implement S3 object deletion when a book is deleted).
* **`Books.java` & `User.java`:** Remove bean validation annotations (`@NotBlank`, `@Email`) from JPA entities since validation is already handled at the DTO layer (`BookRequestDTO`, `RegisterRequestDTO`). Keep database-level constraints (`@Column(nullable = false, unique = true)`).
- [ ] Clean up unused injections, beans, and duplicate entity annotations.

---

### 3.4 Infrastructure & Deployment Latency Note
* **Why local tests were taking 3–7 seconds:** If your local Spring Boot server connects to a remote cloud database (e.g., Supabase, Neon, Railway, or AWS RDS), every single SQL query incurs a round-trip network latency of **300ms–700ms** over the public internet.
* **Best Practices:**
