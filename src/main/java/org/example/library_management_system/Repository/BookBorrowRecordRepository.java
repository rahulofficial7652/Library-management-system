package org.example.library_management_system.Repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.example.library_management_system.Models.BookBorrowRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookBorrowRecordRepository extends JpaRepository<BookBorrowRecord, UUID> {
    boolean existsByUserIdAndBookIdAndStatus(UUID userId, UUID bookId, BookBorrowRecord.BorrowStatus status);

    Optional<BookBorrowRecord> findByIdAndUserIdAndStatus(UUID id, UUID bookId, BookBorrowRecord.BorrowStatus status);

    List<BookBorrowRecord> findByUserIdOrderByIssuedAtDesc(UUID userId);

    boolean existsByBookIdAndStatus(UUID bookId, BookBorrowRecord.BorrowStatus status);
    int countByUserIdAndStatus(UUID userId, BookBorrowRecord.BorrowStatus status);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT r FROM BookBorrowRecord r WHERE r.id = :id AND r.user.id = :userId AND r.status = :status")
    Optional<BookBorrowRecord> findByIdAndUserIdAndStatusWithLock(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("status") BookBorrowRecord.BorrowStatus status
    );

}
