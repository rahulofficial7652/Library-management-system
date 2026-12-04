package org.example.library_management_system.Repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.example.library_management_system.Models.Books;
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
public interface BookRepository extends JpaRepository<Books, UUID> {
    boolean existsByBookTitleAndAuthorNameAndIsDeletedFalse(String title, String author);

    List<Books> findByIsDeletedFalse();

    Optional<Books> findByIdAndIsDeletedFalse(UUID uuid);

    boolean existsByBookTitleIgnoreCaseAndAuthorNameIgnoreCaseAndIdNotAndIsDeletedFalse(String title, String author, UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT b FROM Books b WHERE b.id = :id AND b.isDeleted = false")
    Optional<Books> findByIdWithLock(@Param("id") UUID id);
}
