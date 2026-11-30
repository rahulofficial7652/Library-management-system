package org.example.library_management_system.Controllers;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.AuthDtos.LoginRequestDTO;
import org.example.library_management_system.Dtos.AuthDtos.LoginResponseDTO;
import org.example.library_management_system.Dtos.AuthDtos.RegisterRequestDTO;
import org.example.library_management_system.Dtos.AuthDtos.RegisterResponseDTO;
import org.example.library_management_system.Services.AuthServices;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthServices authServices;

    @PostMapping("/registerUser")
    public ResponseEntity<RegisterResponseDTO> userRegistrationController(@Valid @RequestBody RegisterRequestDTO registerRequestDTO){
        return ResponseEntity.status(HttpStatus.CREATED).body(authServices.registerService(registerRequestDTO));
    }

    @PostMapping("/loginUser")
    public ResponseEntity<LoginResponseDTO> userLoginController(@Valid @RequestBody LoginRequestDTO loginRequestDTO){
        return ResponseEntity.status(HttpStatus.OK).body(authServices.loginService(loginRequestDTO));
    }
}
