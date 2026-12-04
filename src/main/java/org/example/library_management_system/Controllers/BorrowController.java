package org.example.library_management_system.Controllers;


import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BorrowResponseDTO;
import org.example.library_management_system.Services.BorrowService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")

public class BorrowController {

    private final BorrowService borrowService;

    @PostMapping("/borrowBook/{bookId}")
    public ResponseEntity<BorrowResponseDTO> borrowBookController(@PathVariable UUID bookId, Authentication authentication) {
        BorrowResponseDTO responseDTO = borrowService.borrowBook(bookId, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(responseDTO);
    }

    @PostMapping("/returnBook/{borrowId}")
    public ResponseEntity<BorrowResponseDTO> returnBookController(@PathVariable UUID borrowId, Authentication authentication) {
        BorrowResponseDTO responseDTO = borrowService.returnBook(authentication.getName(), borrowId);
        return ResponseEntity.status(HttpStatus.OK)
                .body(responseDTO);
    }

    @GetMapping("/myBooks")
    public ResponseEntity<List<BorrowResponseDTO>> getMyAllBook(Authentication authentication) {
        List<BorrowResponseDTO> responseDTOS = borrowService.myAllBorrowBook(authentication.getName());
        return ResponseEntity.status(HttpStatus.OK)
                .body(responseDTOS);
    }
}
