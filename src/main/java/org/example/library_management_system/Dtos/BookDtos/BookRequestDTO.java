package org.example.library_management_system.Dtos.BookDtos;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BookRequestDTO {

    @NotBlank(message = "Book name is required")
    private String title;
    @NotBlank(message = "Author name is required")
    private String author;
    @NotNull(message = "Price is required")
    @Positive
    private Integer price;
    @Positive
    private Integer length;
    @NotBlank(message = "Category is required")
    private String category;
    @NotBlank(message = "Type is required")
    private String type;
    @NotNull(message = "Total copies is required")
    @Min(value = 1, message = "At least 1 copy is required")
    private Integer totalCopies;
}
