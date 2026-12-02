package org.example.library_management_system.Repository;

import org.example.library_management_system.Models.BookBorrowRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookBorrowRecordRepository extends JpaRepository<BookBorrowRecord, UUID> {
    boolean existsByUserIdAndBookIdAndStatus(UUID userId, UUID bookId, BookBorrowRecord.BorrowStatus status);

    Optional<BookBorrowRecord> findByIdAndUserIdAndStatus(UUID id, UUID bookId, BookBorrowRecord.BorrowStatus status);

    List<BookBorrowRecord> findByUserIdOrderByIssuedAtDesc(UUID userId);
}
