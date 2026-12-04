package org.example.library_management_system.Controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BookDtos.CategoriesRequestDTO;
import org.example.library_management_system.Dtos.BookDtos.CategoriesResponseDTO;
import org.example.library_management_system.Services.CategoriesServices;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")

public class CategoriesController {
    private final CategoriesServices categoriesServices;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/addCategory")
    public ResponseEntity<CategoriesResponseDTO> addCategoriesController(@Valid @RequestBody CategoriesRequestDTO categoriesRequestDTO) {
        CategoriesResponseDTO responseDTO = categoriesServices.addCategory(categoriesRequestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDTO);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/updateCategories/{categoriesId}")
    public ResponseEntity<CategoriesResponseDTO> updateCategoriesController(@Valid @RequestBody CategoriesRequestDTO categoriesRequestDTO, @PathVariable UUID categoriesId) {
        CategoriesResponseDTO responseDTO = categoriesServices.updateCategory(categoriesRequestDTO, categoriesId);
        return ResponseEntity.status(HttpStatus.OK).body(responseDTO);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/deleteCategories/{categoriesId}")
    public ResponseEntity<String> deleteCategoriesDto(@Valid @PathVariable UUID categoriesId) {
        String response = categoriesServices.deleteCategories(categoriesId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/getAllCategories")
    public ResponseEntity<List<CategoriesResponseDTO>> getAllCategories() {
        List<CategoriesResponseDTO> responseDTOS = categoriesServices.allCategory();
        return ResponseEntity.status(HttpStatus.OK).body(responseDTOS);
    }
}
