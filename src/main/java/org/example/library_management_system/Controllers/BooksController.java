package org.example.library_management_system.Controllers;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BookDtos.BookRequestDTO;
import org.example.library_management_system.Dtos.BookDtos.BookResponseDTO;
import org.example.library_management_system.Dtos.BookDtos.BookUploadDtos.BookPresignedUrlResponseDTO;
import org.example.library_management_system.Dtos.BookDtos.BookUploadDtos.BookUploadRequestDTO;
import org.example.library_management_system.Services.BookServices;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor

public class BooksController {

    private final BookServices bookServices;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/addBook")
    public ResponseEntity<BookResponseDTO> createBookController(@Valid @RequestBody BookRequestDTO bookRequestDTO) {
        BookResponseDTO responseDTO = bookServices.addBook(bookRequestDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(responseDTO);
    }

    @GetMapping("/getAllBooks")
    public ResponseEntity<List<BookResponseDTO>> getAllBookController() {
        List<BookResponseDTO> responseDTOS = bookServices.getAllBooks();
        return ResponseEntity.ok(responseDTOS);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/updateBook/{bookId}")
    public ResponseEntity<BookResponseDTO> updateBookController(@Valid @RequestBody BookRequestDTO bookRequestDTO, @PathVariable UUID bookId) {
        BookResponseDTO responseDTO = bookServices.updateBook(bookRequestDTO, bookId);

        return ResponseEntity.status(HttpStatus.OK)
                .body(responseDTO);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/deleteBook/{bookId}")
    public ResponseEntity<String> deleteBookController(@Valid @PathVariable UUID bookId) {
        String deleteResponse = bookServices.deleteBook(bookId);
        return ResponseEntity.ok(deleteResponse);
    }
    //+++++++++++++++++++++++ upload controller +++++++++++++++++++++++++++++++++++++++++++++

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/books/{bookId}/uploadUrl")
    public ResponseEntity<BookPresignedUrlResponseDTO> getUploadUrlController(@PathVariable UUID bookId, @Valid @RequestBody BookUploadRequestDTO requestDTO) {
        BookPresignedUrlResponseDTO responseDTO = bookServices.generateBookUploadUrl(bookId, requestDTO);
        return ResponseEntity.ok(responseDTO);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/books/{bookId}/confirmUpload")
    public ResponseEntity<BookResponseDTO> confirmUploadController(@PathVariable UUID bookId, @RequestParam String s3Key) {
        BookResponseDTO responseDTO = bookServices.confirmUpload(bookId, s3Key);
        return ResponseEntity.ok(responseDTO);
    }

    @GetMapping("/books/{bookId}/read")
    public ResponseEntity<BookPresignedUrlResponseDTO> bookUrlController(@PathVariable UUID bookId, Authentication authentication) {
        return ResponseEntity.ok(bookServices.getBookReadUrl(bookId, authentication.getName()));
    }
}
