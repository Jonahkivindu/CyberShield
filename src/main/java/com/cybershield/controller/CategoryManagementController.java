package com.cybershield.controller;

import com.cybershield.dto.AdminCategoryResponse;
import com.cybershield.dto.CategoryRequest;
import com.cybershield.service.CategoryManagementService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/categories")
public class CategoryManagementController {

    private final CategoryManagementService categoryService;

    public CategoryManagementController(
            CategoryManagementService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<AdminCategoryResponse> getCategories() {
        return categoryService.getAllCategories();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminCategoryResponse createCategory(
            @Valid @RequestBody CategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @PutMapping("/{id}")
    public AdminCategoryResponse updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        return categoryService.updateCategory(id, request);
    }

    @PatchMapping("/{id}/status")
    public AdminCategoryResponse updateStatus(
            @PathVariable Long id,
            @RequestParam Boolean active) {
        return categoryService.updateCategoryStatus(id, active);
    }
}