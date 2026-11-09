package org.example.library_management_system.Security;

import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Enums.UserEnum;
import org.example.library_management_system.Exceptions.ResourceNotFoundException;
import org.example.library_management_system.Exceptions.UnauthorizedException;
import org.example.library_management_system.Models.User;
import org.example.library_management_system.Repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ValidateAdmin {
    private final UserRepository userRepository;

    public void validateAdmin(UUID userId){
        User user = userRepository.findById(userId)
                .orElseThrow(()-> new ResourceNotFoundException("User not found"+ userId));
        if(user.getRole() != UserEnum.Role.ADMIN){
            throw new UnauthorizedException("You are not authorized");
        }
    }
}

