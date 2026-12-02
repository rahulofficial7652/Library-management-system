package org.example.library_management_system.Dtos;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class BorrowResponseDTO {
    private UUID bookId;
    private UUID borrowId;
    private String bookTitle;
    private String status;
    private Integer availableCopes;
    private LocalDateTime issueAt;
    private LocalDateTime dueDate;
    private LocalDateTime returnAt;
}
