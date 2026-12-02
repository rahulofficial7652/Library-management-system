package org.example.library_management_system.Dtos.BookDtos.BookUploadDtos;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BookPresignedUrlResponseDTO {
    private String bookUrl;
    private String s3Key;
    private int expiresInMinute;
}
