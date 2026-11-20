package org.example.library_management_system.Services;

import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.AuthDtos.LoginRequestDTO;
import org.example.library_management_system.Dtos.AuthDtos.LoginResponseDTO;
import org.example.library_management_system.Dtos.AuthDtos.RegisterRequestDTO;
import org.example.library_management_system.Dtos.AuthDtos.RegisterResponseDTO;
import org.example.library_management_system.Enums.UserEnum;
import org.example.library_management_system.Exceptions.ResourceNotFoundException;
import org.example.library_management_system.Models.User;
import org.example.library_management_system.Repository.UserRepository;
import org.example.library_management_system.Security.JwtServices;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthServices {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserDetailsService userDetailsService;
    private final AuthenticationManager authenticationManager;
    private final JwtServices jwtServices;

    // ++++++++++++++++++++++++ User Registration Services ++++++++++++++++++++++++++++++++++++ \\
    public RegisterResponseDTO registerService(RegisterRequestDTO signupRequestDTO) {
        if (userRepository.existsByEmail(signupRequestDTO.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        User user = new User();
        user.setUsername(signupRequestDTO.getUserName());
        user.setEmail(signupRequestDTO.getEmail());
        user.setPassword(passwordEncoder.encode(signupRequestDTO.getPassword()));
        user.setRole(UserEnum.Role.USER);

        User saveUser = userRepository.save(user);

        UserDetails userDetails = userDetailsService.loadUserByUsername(saveUser.getEmail());
        String token = jwtServices.generateToken(userDetails, saveUser.getRole().name());

        return new RegisterResponseDTO(
                saveUser.getId(),
                saveUser.getUsername(),
                saveUser.getEmail(),
                token
        );
    }
    // ++++++++++++++++++++++++ User Login Services ++++++++++++++++++++++++++++++++++++ \\

    public LoginResponseDTO loginService(LoginRequestDTO loginRequestDTO) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequestDTO.getEmail(),
                        loginRequestDTO.getPassword()
                )
        );
        User user = userRepository.findByEmail(loginRequestDTO.getEmail()).orElseThrow(() -> new ResourceNotFoundException("User not found with this email " + loginRequestDTO.getEmail()));

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        assert userDetails != null;
        String token = jwtServices.generateToken(userDetails, user.getRole().name());

        return new LoginResponseDTO(
                user.getId(),
                user.getUsername(),
                token
        );
    }
    // ++++++++++++++++++++++++ User Logout Services ++++++++++++++++++++++++++++++++++++ \\

}

