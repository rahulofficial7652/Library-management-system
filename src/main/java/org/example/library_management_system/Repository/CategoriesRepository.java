package org.example.library_management_system.Repository;

import org.example.library_management_system.Models.Categories;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoriesRepository extends JpaRepository<Categories, UUID> {
    boolean existsByNameIgnoreCaseAndIsDeletedFalse(String name);

    Optional<Categories> findByNameIgnoreCaseAndIsDeletedFalse(String name);

    Optional<Categories> findByIdAndIsDeletedFalse(UUID id);

    List<Categories> findByIsDeletedFalse();
}
