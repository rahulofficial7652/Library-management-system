package org.example.library_management_system.Services;

import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BookDtos.BookRequestDTO;
import org.example.library_management_system.Dtos.BookDtos.BookResponseDTO;
import org.example.library_management_system.Enums.BookEnums;
import org.example.library_management_system.Exceptions.ResourceConflictException;
import org.example.library_management_system.Exceptions.ResourceNotFoundException;
import org.example.library_management_system.Models.Books;
import org.example.library_management_system.Models.Categories;
import org.example.library_management_system.Repository.BookRepository;
import org.example.library_management_system.Repository.CategoriesRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookServices {

    private final BookRepository bookRepository;
    private final CategoriesRepository categoriesRepository;

    // +++++++++++++++++++++++++++ Book Add Service ++++++++++++++++++++++++++++++++++++++++++++++++++ \\
    @Transactional
    public BookResponseDTO addBook(BookRequestDTO bookRequestDTO) {

        boolean existBook = bookRepository.existsByBookTitleAndAuthorNameAndIsDeletedFalse(
                bookRequestDTO.getTitle(),
                bookRequestDTO.getAuthor()
        );
        if (existBook) {
            throw new ResourceConflictException("This book by the same author already exists");
        }

        Categories categories = categoriesRepository.findByNameIgnoreCaseAndIsDeletedFalse(bookRequestDTO.getCategory().trim()).orElseThrow(() -> new ResourceNotFoundException("Category" + bookRequestDTO.getCategory() + "no found"));

        Books book = new Books();
        book.setBookTitle(bookRequestDTO.getTitle());
        book.setAuthorName(bookRequestDTO.getAuthor());
        book.setPrice(bookRequestDTO.getPrice());
        book.setBookLength(bookRequestDTO.getLength());
        book.setCategory(categories);
        book.setBookType(parseBookType(bookRequestDTO.getType()));
        book.setTotalCopies(bookRequestDTO.getTotalCopies());
        book.setAvailableCopies(bookRequestDTO.getTotalCopies());

        Books saveBook = bookRepository.save(book);
        return mapToResponseDTO(saveBook);
    }

    // +++++++++++++++++++++++++++ Book Update Service ++++++++++++++++++++++++++++++++++++++++++++++++++ \\
    @Transactional
    public BookResponseDTO updateBook(BookRequestDTO bookRequestDTO, UUID bookId) {

        Books book = findActiveBookById(bookId);
        boolean existBook = bookRepository.existsByBookTitleAndAuthorNameAndIdNotAndIsDeletedFalse(
                bookRequestDTO.getTitle(),
                bookRequestDTO.getAuthor(),
                bookId
        );
        if (existBook) {
            throw new ResourceConflictException("This book by the same author already exists");
        }

        Categories categories = categoriesRepository.findByNameIgnoreCaseAndIsDeletedFalse(bookRequestDTO.getCategory().trim()).orElseThrow(() -> new ResourceNotFoundException("Category" + bookRequestDTO.getCategory() + "no found"));

        int currentlyIssued = book.getTotalCopies() - book.getAvailableCopies();
        int newTotal = bookRequestDTO.getTotalCopies();
        if (newTotal < currentlyIssued) {
            throw new IllegalArgumentException("Total copies cannot be less than currently issued copies (" + currentlyIssued + ")");
        }
        book.setTotalCopies(newTotal);
        book.setAvailableCopies(newTotal - currentlyIssued);

        book.setBookTitle(bookRequestDTO.getTitle());
        book.setAuthorName(bookRequestDTO.getAuthor());
        book.setPrice(bookRequestDTO.getPrice());
        book.setBookLength(bookRequestDTO.getLength());
        book.setCategory(categories);
        book.setBookType(parseBookType(bookRequestDTO.getType()));

        Books updateBook = bookRepository.save(book);
        return mapToResponseDTO(updateBook);
    }

    // +++++++++++++++++++++++++++ Book Delete Service ++++++++++++++++++++++++++++++++++++++++++++++++++ \\
    @Transactional
    public String deleteBook(UUID bookId) {

        Books findBook = findActiveBookById(bookId);

        findBook.setDeleted(true);
        findBook.setDeletedAt(LocalDateTime.now());

        bookRepository.save(findBook);
        return "Book deleted successfully";
    }

    // +++++++++++++++++++++++++++ Get All Books Service ++++++++++++++++++++++++++++++++++++++++++++++++ \\
    public List<BookResponseDTO> getAllBooks() {
        return bookRepository.findByIsDeletedFalse()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    private Books findActiveBookById(UUID bookId) {
        return bookRepository.findByIdAndIsDeletedFalse(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));
    }

    private BookEnums.BookType parseBookType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Book type cannot be blank");
        }
        try {
            return BookEnums.BookType.valueOf(type.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid book type: " + type + ". Allowed values: " + java.util.Arrays.toString(BookEnums.BookType.values()));
        }
    }

    private BookResponseDTO mapToResponseDTO(Books book) {
        return BookResponseDTO.builder()
                .id(book.getId())
                .title(book.getBookTitle())
                .author(book.getAuthorName())
                .price(book.getPrice())
                .length(book.getBookLength())
                .bookUrl(book.getBookUrl())
                .createdAt(book.getCreatedAt())
                .totalCopies(book.getTotalCopies())
                .availableCopies(book.getAvailableCopies())
                .category(book.getCategory() != null ? book.getCategory().getName() : null)
                .type(book.getBookType() != null ? book.getBookType().name() : null)
                .build();
    }
}