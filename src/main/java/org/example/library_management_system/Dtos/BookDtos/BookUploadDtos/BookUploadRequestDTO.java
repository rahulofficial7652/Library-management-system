package org.example.library_management_system.Dtos.BookDtos.BookUploadDtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BookUploadRequestDTO {
    @NotBlank
    private String fileName;

    @NotBlank(message = "Content type is required")
    private String contentType;

}
