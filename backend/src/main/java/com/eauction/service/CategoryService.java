package com.eauction.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eauction.dto.CategoryRequest;
import com.eauction.dto.CategoryResponse;
import com.eauction.entity.Category;
import com.eauction.exception.DuplicateResourceException;
import com.eauction.exception.ResourceNotFoundException;
import com.eauction.repository.CategoryRepository;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }
        return toResponse(categoryRepository.save(new Category(name)));
    }

    public CategoryResponse update(Long categoryId, CategoryRequest request) {
        Category category = getCategory(categoryId);
        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(categoryId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Category already exists: " + name);
                });
        category.setName(name);
        return toResponse(categoryRepository.save(category));
    }

    public void deactivate(Long categoryId) {
        Category category = getCategory(categoryId);
        category.setActive(false);
    }

    private Category getCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + categoryId));
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.isActive());
    }
}
