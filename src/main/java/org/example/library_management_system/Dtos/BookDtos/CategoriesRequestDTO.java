package org.example.library_management_system.Dtos.BookDtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CategoriesRequestDTO {

    @NotBlank(message = "Book Categories are required")
    @Size(min = 2, max = 50, message = "Category name must be between 2 and 50 characters")
    private String name;
    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;
}
