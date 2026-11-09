package org.example.library_management_system.Services;

import lombok.RequiredArgsConstructor;
import org.example.library_management_system.Dtos.BookDtos.CategoriesRequestDTO;
import org.example.library_management_system.Dtos.BookDtos.CategoriesResponseDTO;
import org.example.library_management_system.Exceptions.ResourceConflictException;
import org.example.library_management_system.Exceptions.ResourceNotFoundException;
import org.example.library_management_system.Models.Categories;
import org.example.library_management_system.Models.User;
import org.example.library_management_system.Repository.CategoriesRepository;
import org.example.library_management_system.Security.ValidateAdmin;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriesServices {
    private final CategoriesRepository categoriesRepository;
    private final ValidateAdmin validateAdmin;
    @Transactional
    public CategoriesResponseDTO addCategory(CategoriesRequestDTO categoriesRequestDTO, UUID userId) {
        validateAdmin.validateAdmin(userId);
        boolean existBook = categoriesRepository.existsByNameIgnoreCaseAndIsDeletedFalse(categoriesRequestDTO.getName().trim());

        if (existBook) {
            throw new ResourceConflictException("This category already exist");
        }

        Categories createCategories = new Categories();
        createCategories.setName(categoriesRequestDTO.getName().trim());
        createCategories.setDescription(categoriesRequestDTO.getDescription());

        Categories saveCategories = categoriesRepository.save(createCategories);
        return mapToDTO(saveCategories);
    }

    @Transactional
    public CategoriesResponseDTO updateCategory(CategoriesRequestDTO categoriesRequestDTO, UUID userId, UUID categoryId) {
        validateAdmin.validateAdmin(userId);
        Categories updateBook = findCategoryOrThrow(categoryId);

        String newName = categoriesRequestDTO.getName().trim();


        if (!updateBook.getName().equalsIgnoreCase(newName) &&
                categoriesRepository.existsByNameIgnoreCaseAndIsDeletedFalse(newName)) {
            throw new ResourceConflictException("Category with name '" + newName + "' already exists");
        }

        updateBook.setName(categoriesRequestDTO.getName().trim());
        updateBook.setDescription(categoriesRequestDTO.getDescription());

        Categories saveUpdateBook = categoriesRepository.save(updateBook);

        return mapToDTO(saveUpdateBook);

    }

    //++++++++++++++++++++++++++++++++ helper +++++++++++++++++++++++++++++++++++++\\\\
    //find duplicate category
    private Categories findCategoryOrThrow(UUID categoryId) {
        return categoriesRepository.findByIdAndIsDeletedFalse(categoryId).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private CategoriesResponseDTO mapToDTO(Categories categories) {
        return CategoriesResponseDTO.builder()
                .id(categories.getId())
                .name(categories.getName())
                .description(categories.getDescription())
                .createdAt(categories.getCreatedAt())
                .build();
    }
}
