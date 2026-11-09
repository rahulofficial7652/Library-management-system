package org.example.library_management_system.Dtos.BookDtos;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CategoriesResponseDTO {
    private UUID id;
    private String name;
    private String description;
    private LocalDateTime createdAt;
}
