package org.example.library_management_system.Dtos.AuthDtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RegisterRequestDTO {
    @NotBlank(message = "User Name is required")
    private String userName;
    @NotBlank
    @Email(message = "Enter the valid email")
    private String email;
    @NotBlank(message = "Password must required")
    @Size(min = 6)
    private String password;
}
