# 🛡️ Backend Security & Code Audit Report

> **Project:** Library Management System  
> **Scope:** Full Backend Static, Concurrency & Security Review  
> **Status:** 13 Issues Identified (2 Critical, 5 High, 6 Medium)

---

## 📊 Audit Summary

| Priority | Severity Level | Total Issues | Resolved | Status |
| :---: | :--- | :---: | :---: | :--- |
| 🔴 | **CRITICAL** | 2 | 0 | `Action Required` |
| 🟠 | **HIGH** | 5 | 0 | `Pending` |
| 🟡 | **MEDIUM** | 6 | 0 | `Pending` |
| 🟢 | **LOW** | - | - | *Truncated in report* |

---

## 🔴 CRITICAL — Immediate Action Required

### - [ ] 1. Concurrent Return Race Condition (Inventory Inflation)
* **File:** [`BorrowService.java`](src/main/java/org/example/library_management_system/Services/BorrowService.java) → `returnBook()`
* **Issue:** The issued-record status is read before acquiring the book lock, and the borrow record itself is neither locked nor revalidated. Concurrent return requests can both observe `ISSUED` and each increment `availableCopies`.
* **Failure Scenario:** Two concurrent return requests for the same borrow record both pass the status lookup, serialize on the book lock, and each adds `+1` to inventory—inflating available stock beyond actual copies.

---

### - [ ] 2. Unsynchronized Stock Update Race Condition
* **File:** [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `updateBook()`
* **Issue:** Inventory updates read and write `totalCopies` and `availableCopies` without the pessimistic lock used during borrowing, and the entity lacks a `@Version` field for optimistic locking.
* **Failure Scenario:** An admin updates `totalCopies` at the exact moment a member borrows a book; depending on commit order, the admin's save overwrites the borrower's availability decrement with stale counts.

---

## 🟠 HIGH — Major Business Logic & Validation Flaws

### - [ ] 3. Soft-Deleting Books with Active Borrows Blocks Returns
* **Files:** 
  * [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `deleteBook()`
  * [`BorrowService.java`](src/main/java/org/example/library_management_system/Services/BorrowService.java) → `returnBook()`
* **Issue:** Deleting a book does not reject or check for active (`ISSUED`) borrow records. The return flow later queries only active (non-deleted) books, preventing borrowed deleted books from ever being returned.
* **Failure Scenario:** An admin soft-deletes a currently borrowed book; the borrower’s subsequent return API call fails with `Not Found`, leaving the loan permanently `ISSUED`.

---

### - [ ] 4. Missing Late Fine Calculation on Book Return
* **File:** [`BorrowService.java`](src/main/java/org/example/library_management_system/Services/BorrowService.java) → `returnBook()`
* **Issue:** The return flow records `returnedAt` and sets status to `RETURNED`, but does not calculate or persist overdue fines, and the response DTO exposes no fine amount.
* **Failure Scenario:** A member returns a book past its `dueDate`; the system marks it returned without charging or displaying any overdue fine.

---

### - [ ] 5. Missing Maximum Active Loans Limit per Member
* **File:** [`BorrowService.java`](src/main/java/org/example/library_management_system/Services/BorrowService.java) → `borrowBook()`
* **Issue:** The method prevents borrowing duplicate copies of the *same* book, but does not enforce the maximum active loans limit per member.
* **Failure Scenario:** A single user repeatedly borrows different available titles and exceeds the allowed per-member borrow quota.

---

### - [ ] 6. `NullPointerException` Risk on Missing `length` Field
* **Files:** 
  * [`BookRequestDTO.java`](src/main/java/org/example/library_management_system/Dtos/BookDtos/BookRequestDTO.java) → `length`
  * [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `addBook()`, `updateBook()`
* **Issue:** `length` is annotated with `@Positive` but lacks `@NotNull`. A `null` value passes bean validation and throws an unhandled `NullPointerException` when unboxed into a primitive field.
* **Failure Scenario:** An admin sends a valid request omitting `length`; the API crashes with an unexpected `500 Internal Server Error` instead of `400 Bad Request`.

---

### - [ ] 7. Incomplete Request Validation on User Registration
* **Files:** 
  * [`RegisterRequestDTO.java`](src/main/java/org/example/library_management_system/Dtos/AuthDtos/RegisterRequestDTO.java)
  * [`AuthServices.java`](src/main/java/org/example/library_management_system/Services/AuthServices.java) → `registerService()`
* **Issue:** `userName` lacks `@NotBlank`, and `password` has `@Size` without `@NotBlank`. Missing or blank values bypass DTO validation and fail later during password encoding or entity persistence.
* **Failure Scenario:** A client submits registration with a blank username or `null` password, triggering a `500` server error instead of a clean `400` validation response.

---

## 🟡 MEDIUM — Edge Cases, Performance & API Design

### - [ ] 8. Unbounded Queries & N+1 Query Risk
* **Files:** 
  * [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `getAllBooks()`
  * [`BorrowService.java`](src/main/java/org/example/library_management_system/Services/BorrowService.java) → `myAllBorrowBook()`
* **Issue:** Both endpoints load full unpaginated lists and access lazy-loaded associations inside stream mappings, triggering extra queries per row and high memory usage.
* **Failure Scenario:** As catalog size or user borrow history grows, list endpoints execute dozens of extra SQL queries per request and degrade response latency.

---

### - [ ] 9. Missing Database-Level Uniqueness Constraints
* **Files:** 
  * [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `addBook()`, `updateBook()`
  * [`CategoriesServices.java`](src/main/java/org/example/library_management_system/Services/CategoriesServices.java) → `addCategory()`, `updateCategory()`
* **Issue:** Uniqueness for book title/author and category name relies solely on case-sensitive application-level pre-checks without database unique constraints.
* **Failure Scenario:** Concurrent admin requests or different letter casing (e.g., `"Java"` vs `"java"`) bypass duplicate checks and create duplicate records.

---

### - [ ] 10. Unverified S3 Object Existence & File Type on Upload Confirmation
* **File:** [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `generateBookUploadUrl()`, `confirmUpload()`
* **Issue:** Upload trusts the client-supplied `contentType`, and confirmation saves any key matching the prefix without checking via S3 (`HeadObject`) if the file actually exists, is a genuine PDF, or meets size limits.
* **Failure Scenario:** An uploader confirms a non-existent key or uploads a disguised non-PDF file; borrowers later receive broken or invalid download URLs.

---

### - [ ] 11. Lack of Rate Limiting on Public Auth Endpoints
* **Files:** 
  * [`AuthController.java`](src/main/java/org/example/library_management_system/Controllers/AuthController.java) → `userLoginController()`, `userRegistrationController()`
  * [`SecurityConfig.java`](src/main/java/org/example/library_management_system/Security/SecurityConfig.java) → `securityFilterChain()`
* **Issue:** Public authentication and registration routes have no throttling or brute-force protection.
* **Failure Scenario:** Automated scripts can flood `/login` with credential-stuffing attempts or spam `/register` to exhaust database resources.

---

### - [ ] 12. E-Book Borrow & Read Flow Blocked by Zero Physical Copies
* **Files:** 
  * [`BookServices.java`](src/main/java/org/example/library_management_system/Services/BookServices.java) → `addBook()`
  * [`BorrowService.java`](src/main/java/org/example/library_management_system/Services/BorrowService.java) → `borrowBook()`, `getBookReadUrl()`
* **Issue:** E-books can be created with `totalCopies = 0`, yet `borrowBook()` enforces `availableCopies > 0`, and `getBookReadUrl()` requires an active borrow record.
* **Failure Scenario:** An admin adds an e-book with `0` physical copies; no member can borrow it, locking everyone out of reading the e-book.

---

### - [ ] 13. Concurrent Duplicate Registration Returns `500` Instead of `409`
* **Files:** 
  * [`AuthServices.java`](src/main/java/org/example/library_management_system/Services/AuthServices.java) → `registerService()`
  * [`GlobalExceptionHandler.java`](src/main/java/org/example/library_management_system/Exceptions/GlobalExceptionHandler.java) → `handleException()`
* **Issue:** Concurrent registrations with the same email can both pass `existsByEmail()`, causing the database unique constraint to throw `DataIntegrityViolationException`, which falls into the generic `500` handler.
* **Failure Scenario:** Two simultaneous signup requests with the same email result in an internal server error (`500`) instead of `409 Conflict`.
