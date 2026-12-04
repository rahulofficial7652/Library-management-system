package org.example.library_management_system.Services;

import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BorrowResponseDTO;
import org.example.library_management_system.Exceptions.ResourceConflictException;
import org.example.library_management_system.Exceptions.ResourceNotFoundException;
import org.example.library_management_system.Models.BookBorrowRecord;
import org.example.library_management_system.Models.Books;
import org.example.library_management_system.Models.User;
import org.example.library_management_system.Repository.BookBorrowRecordRepository;
import org.example.library_management_system.Repository.BookRepository;
import org.example.library_management_system.Repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BorrowService {
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final BookBorrowRecordRepository borrowRecordRepository;

    //+++++++++++++++++++++++++++ Borrow Book ++++++++++++++++++++++++++++++++++++++++\\
    @Transactional
    public BorrowResponseDTO borrowBook(UUID bookId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        int totalBorrowBook = borrowRecordRepository.countByUserIdAndStatus(user.getId(), BookBorrowRecord.BorrowStatus.ISSUED);

        if(totalBorrowBook >=5){
            throw new ResourceConflictException("You cannot borrow more than 5 books at a time");
        }

        Books books = bookRepository.findByIdWithLock(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found or already deleted"));
        if (books.getAvailableCopies() <= 0) {
            throw new ResourceConflictException("Book out of stock");
        }
        boolean alreadyBorrow = borrowRecordRepository.existsByUserIdAndBookIdAndStatus(user.getId(), bookId, BookBorrowRecord.BorrowStatus.ISSUED);
        if (alreadyBorrow) {
            throw new ResourceConflictException("Book already borrowed and not return yet");
        }

        books.setAvailableCopies(books.getAvailableCopies() - 1);
        bookRepository.save(books);

        BookBorrowRecord record = BookBorrowRecord.builder()
                .user(user)
                .book(books)
                .status(BookBorrowRecord.BorrowStatus.ISSUED)
                .issuedAt(LocalDateTime.now())
                .dueDate(LocalDateTime.now()
                        .plusDays(14))
                .build();

        BookBorrowRecord savedRecord = borrowRecordRepository.save(record);
        return mapToDTO(savedRecord, books.getAvailableCopies());
    }

    //+++++++++++++++++++++++++++ Return Book ++++++++++++++++++++++++++++++++++++++++\\
    @Transactional

    public BorrowResponseDTO returnBook(String userEmail, UUID borrowId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BookBorrowRecord record = borrowRecordRepository.findByIdAndUserIdAndStatusWithLock(borrowId, user.getId(), BookBorrowRecord.BorrowStatus.ISSUED)
                .orElseThrow(() -> new ResourceNotFoundException("Active record not found"));

        Books books = bookRepository.findByIdWithLock(record.getBook().getId()).orElseThrow(() -> new ResourceNotFoundException("Book not found"));

        record.setStatus(BookBorrowRecord.BorrowStatus.RETURNED);
        record.setReturnedAt(LocalDateTime.now());
        borrowRecordRepository.save(record);

        books.setAvailableCopies(books.getAvailableCopies() + 1);
        bookRepository.save(books);

        return mapToDTO(record, books.getAvailableCopies());
    }

    //+++++++++++++++++++++++++++ get All purchase Book ++++++++++++++++++++++++++++++++++++++++\\


    public List<BorrowResponseDTO> myAllBorrowBook(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return borrowRecordRepository.findByUserIdOrderByIssuedAtDesc(user.getId())
                .stream()
                .map(record -> mapToDTO(record, record.getBook()
                        .getAvailableCopies()))
                .toList();
    }


    private BorrowResponseDTO mapToDTO(BookBorrowRecord record, Integer remainCopies) {
        return BorrowResponseDTO
                .builder().
                borrowId(record.getId())
                .bookId(record.getBook()
                        .getId())
                .bookTitle(record.getBook()
                        .getBookTitle())
                .status(record.getStatus()
                        .name())
                .availableCopes(remainCopies)
                .issueAt(record.getIssuedAt())
                .dueDate(record.getDueDate())
                .returnAt(record.getReturnedAt())
                .build();
    }
}
