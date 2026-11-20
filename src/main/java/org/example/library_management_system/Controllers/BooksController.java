package org.example.library_management_system.Controllers;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BookDtos.BookRequestDTO;
import org.example.library_management_system.Dtos.BookDtos.BookResponseDTO;
import org.example.library_management_system.Services.BookServices;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
    public ResponseEntity<BookResponseDTO> createBookController(@Valid @RequestBody BookRequestDTO bookRequestDTO){
        BookResponseDTO responseDTO = bookServices.addBook(bookRequestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    @GetMapping("/getAllBooks")
    public ResponseEntity<List<BookResponseDTO>> getAllBookController(){
        List<BookResponseDTO> responseDTOS = bookServices.getAllBooks();
        return ResponseEntity.ok(responseDTOS);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/updateBook/{bookId}")
    public ResponseEntity<BookResponseDTO> updateBookController(@Valid @RequestBody BookRequestDTO bookRequestDTO, @PathVariable UUID bookId){
        BookResponseDTO responseDTO = bookServices.updateBook(bookRequestDTO, bookId);

        return ResponseEntity.status(HttpStatus.OK).body(responseDTO);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/deleteBook/{bookId}")
    public ResponseEntity<String> deleteBookController(@Valid @PathVariable UUID bookId){
        String deleteResponse = bookServices.deleteBook(bookId);
        return ResponseEntity.ok(deleteResponse);
    }

}
