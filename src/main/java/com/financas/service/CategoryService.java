package com.financas.service;

import com.financas.domain.Category;
import com.financas.domain.TransactionNature;
import com.financas.dto.CategoryRequest;
import com.financas.exception.ResourceNotFoundException;
import com.financas.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public List<Category> findByNature(TransactionNature nature) {
        return categoryRepository.findByNature(nature);
    }

    public Category findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada: " + id));
    }

    public Category create(CategoryRequest request) {
        var category = new Category(request.name(), request.nature(), normalizeColor(request.color(), request.nature()));
        return categoryRepository.save(category);
    }

    public Category update(Long id, CategoryRequest request) {
        var category = findById(id);
        category.setName(request.name());
        category.setNature(request.nature());
        category.setColor(normalizeColor(request.color(), request.nature()));
        return categoryRepository.save(category);
    }

    public void delete(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Categoria não encontrada: " + id);
        }
        categoryRepository.deleteById(id);
    }

    private String normalizeColor(String color, TransactionNature nature) {
        if (color != null && !color.isBlank()) {
            return color;
        }
        return nature == TransactionNature.RECEITA ? "#16a34a" : "#dc2626";
    }
}
