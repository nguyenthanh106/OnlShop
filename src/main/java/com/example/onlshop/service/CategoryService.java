package com.example.onlshop.service;

import com.example.onlshop.dto.CategoryRequest;
import com.example.onlshop.dto.CategoryResponse;
import com.example.onlshop.entity.Category;
import com.example.onlshop.exception.DuplicateResourceException;
import com.example.onlshop.exception.ResourceNotFoundException;
import com.example.onlshop.repos.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll(Sort.by("id").ascending())
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    public CategoryResponse getById(Long id) {
        return CategoryResponse.from(findEntityById(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new DuplicateResourceException("Slug '" + request.slug() + "' đã tồn tại");
        }
        Category category = Category.builder()
                .name(request.name().trim())
                .slug(request.slug().trim().toLowerCase())
                .description(request.description())
                .build();
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findEntityById(id);
        String normalizedSlug = request.slug().trim().toLowerCase();

        if (categoryRepository.existsBySlugAndIdNot(normalizedSlug, id)) {
            throw new DuplicateResourceException("Slug '" + normalizedSlug + "' đã tồn tại");
        }
        category.setName(request.name().trim());
        category.setSlug(normalizedSlug);
        category.setDescription(request.description());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        Category category = findEntityById(id);
        categoryRepository.delete(category);
    }

    private Category findEntityById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục id = " + id));
    }
}
