package org.example.library_management_system.Services;

import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BookDtos.BookRequestDTO;
import org.example.library_management_system.Dtos.BookDtos.BookResponseDTO;
import org.example.library_management_system.Dtos.BookDtos.BookUploadDtos.BookPresignedUrlResponseDTO;
import org.example.library_management_system.Dtos.BookDtos.BookUploadDtos.BookUploadRequestDTO;
import org.example.library_management_system.Enums.BookEnums;
import org.example.library_management_system.Exceptions.ResourceConflictException;
import org.example.library_management_system.Exceptions.ResourceNotFoundException;
import org.example.library_management_system.Exceptions.UnauthorizedException;
import org.example.library_management_system.Models.BookBorrowRecord;
import org.example.library_management_system.Models.Books;
import org.example.library_management_system.Models.Categories;
import org.example.library_management_system.Models.User;
import org.example.library_management_system.Repository.BookBorrowRecordRepository;
import org.example.library_management_system.Repository.BookRepository;
import org.example.library_management_system.Repository.CategoriesRepository;
import org.example.library_management_system.Repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookServices {

    private final S3Service s3Service;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final CategoriesRepository categoriesRepository;
    private final BookBorrowRecordRepository borrowRecordRepository;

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

        Categories categories = categoriesRepository.findByNameIgnoreCaseAndIsDeletedFalse(bookRequestDTO.getCategory()
                        .trim())
                .orElseThrow(() -> new ResourceNotFoundException("Category" + bookRequestDTO.getCategory() + "no found"));

        BookEnums.BookType parsedType = parseBookType(bookRequestDTO.getType());
        if (parsedType != BookEnums.BookType.EBOOK && bookRequestDTO.getTotalCopies() < 1) {
            throw new IllegalArgumentException("Physical books must have at least 1 copy");
        }

        Books book = new Books();
        book.setBookTitle(bookRequestDTO.getTitle());
        book.setAuthorName(bookRequestDTO.getAuthor());
        book.setPrice(bookRequestDTO.getPrice());
        book.setBookLength(bookRequestDTO.getLength());
        book.setCategory(categories);
        book.setBookType(parsedType);
        book.setTotalCopies(bookRequestDTO.getTotalCopies());
        book.setAvailableCopies(bookRequestDTO.getTotalCopies());

        Books saveBook = bookRepository.save(book);
        return mapToResponseDTO(saveBook);
    }

    // +++++++++++++++++++++++++++ Book Update Service ++++++++++++++++++++++++++++++++++++++++++++++++++ \\
    @Transactional
    public BookResponseDTO updateBook(BookRequestDTO bookRequestDTO, UUID bookId) {

        Books book = bookRepository.findByIdWithLock(bookId).orElseThrow(()-> new ResourceNotFoundException("Book not found with id: " + bookId));
        boolean existBook = bookRepository.existsByBookTitleIgnoreCaseAndAuthorNameIgnoreCaseAndIdNotAndIsDeletedFalse(
                bookRequestDTO.getTitle().trim(),
                bookRequestDTO.getAuthor(),
                bookId
        );
        if (existBook) {
            throw new ResourceConflictException("This book by the same author already exists");
        }

        Categories categories = categoriesRepository.findByNameIgnoreCaseAndIsDeletedFalse(bookRequestDTO.getCategory()
                        .trim())
                .orElseThrow(() -> new ResourceNotFoundException("Category " + bookRequestDTO.getCategory() + " no found"));

        BookEnums.BookType parsedType = parseBookType(bookRequestDTO.getType());
        if (parsedType != BookEnums.BookType.EBOOK && bookRequestDTO.getTotalCopies() < 1) {
            throw new IllegalArgumentException("Physical books must have at least 1 copy");
        }

        int currentlyIssued = book.getTotalCopies() - book.getAvailableCopies();
        int newTotal = bookRequestDTO.getTotalCopies();
        if (newTotal < currentlyIssued) {
            throw new IllegalArgumentException("Total copies cannot be less than currently issued copies (" + currentlyIssued + ")");
        }
        book.setTotalCopies(newTotal);
        book.setAvailableCopies(newTotal - currentlyIssued);
        book.setBookTitle(bookRequestDTO.getTitle().trim());
        book.setAuthorName(bookRequestDTO.getAuthor());
        book.setPrice(bookRequestDTO.getPrice());
        book.setBookLength(bookRequestDTO.getLength());
        book.setCategory(categories);
        book.setBookType(parsedType);

        Books updateBook = bookRepository.save(book);
        return mapToResponseDTO(updateBook);
    }

    // +++++++++++++++++++++++++++ Book Delete Service ++++++++++++++++++++++++++++++++++++++++++++++++++ \\
    @Transactional
    public String deleteBook(UUID bookId) {

        Books findBook = bookRepository.findByIdWithLock(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));
        boolean isIssuedBook = borrowRecordRepository.existsByBookIdAndStatus(bookId, BookBorrowRecord.BorrowStatus.ISSUED);
        if(isIssuedBook){
            throw new ResourceConflictException("This is is already issued, you can not delete");
        }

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

    //+++++++++++++++++++++++++++++++++++++ E-Book upload method +++++++++++++++++++++++++++++++++++++++++++++++++\\

    public BookPresignedUrlResponseDTO generateBookUploadUrl(UUID bookId, BookUploadRequestDTO bookUploadRequestDTO) {
        Books book = findActiveBookById(bookId);

        if(book.getBookType() != BookEnums.BookType.EBOOK){
            throw new IllegalArgumentException("PDF upload is only allowed for EBOOK type books");
        }
        if (!"application/pdf".equalsIgnoreCase(bookUploadRequestDTO.getContentType()
                .trim())) {
            throw new IllegalArgumentException("Only pdf files are allowed");
        }
        String cleanFileName = bookUploadRequestDTO.getFileName()
                .trim()
                .replaceAll("[^a-zA-Z0-9._-]", "_");

        String s3Key = "books/" + book.getId() + "/" + UUID.randomUUID() + "-" + cleanFileName;
        String uploadUrl = s3Service.generatePresignedUploadUrl(s3Key, "application/pdf");
        return BookPresignedUrlResponseDTO.builder()
                .bookUrl(uploadUrl)
                .s3Key(s3Key)
                .expiresInMinute(10)
                .build();
    }

    @Transactional
    public BookResponseDTO confirmUpload(UUID bookId, String s3Key) {
        Books book = findActiveBookById(bookId);
        if(book.getBookType() != BookEnums.BookType.EBOOK){
            throw new IllegalArgumentException("Only pdf files are allowed");
        }
        if (s3Key == null || !s3Key.startsWith("books/" + bookId + "/")) {
            throw new IllegalArgumentException("Url is not valid");
        }
        book.setBookUrl(s3Key);
        return mapToResponseDTO(bookRepository.save(book));
    }

    public BookPresignedUrlResponseDTO getBookReadUrl(UUID bookId, String userEmail) {
        Books book = findActiveBookById(bookId);

        if (book.getBookType() != BookEnums.BookType.EBOOK || book.getBookUrl() == null || book.getBookUrl().isBlank()) {
            throw new ResourceNotFoundException("PDF is not available for this book");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean hasBorrowed = borrowRecordRepository.existsByUserIdAndBookIdAndStatus(
                user.getId(),
                bookId,
                BookBorrowRecord.BorrowStatus.ISSUED
        );

        if (!hasBorrowed) {
            throw new UnauthorizedException("You must borrow this book first to read it");
        }

        String downloadUrl = s3Service.generatePresignedDownloadUrl(book.getBookUrl());

        return BookPresignedUrlResponseDTO.builder()
                .bookUrl(downloadUrl)
                .s3Key(book.getBookUrl())
                .expiresInMinute(15)
                .build();
    }

    ///////////////////////////////////////////////////  Helper Method /////////////////////////////////////////////////////////////////////////////////////////////
    private Books findActiveBookById(UUID bookId) {
        return bookRepository.findByIdAndIsDeletedFalse(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));
    }

    private BookEnums.BookType parseBookType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Book type cannot be blank");
        }
        try {
            return BookEnums.BookType.valueOf(type.toUpperCase()
                    .trim());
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
                .createdAt(book.getCreatedAt())
                .totalCopies(book.getTotalCopies())
                .availableCopies(book.getAvailableCopies())
                .category(book.getCategory() != null ? book.getCategory().getName() : null)
                .hasPdf(book.getBookUrl() != null && !book.getBookUrl().isBlank())
                .type(book.getBookType() != null ? book.getBookType().name() : null)
                .build();
    }
}