package io.benedetto.springboottoheroku.service;

import io.benedetto.springboottoheroku.config.DemoProperties;
import io.benedetto.springboottoheroku.controller.ApiException;
import io.benedetto.springboottoheroku.controller.dto.CategoryRequest;
import io.benedetto.springboottoheroku.model.Category;
import io.benedetto.springboottoheroku.repository.RepoCategory;
import io.benedetto.springboottoheroku.repository.RepoProduct;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServCategory {

    private final RepoCategory repoCategory;
    private final RepoProduct repoProduct;
    private final DemoProperties demoProperties;
    private final DemoMaintenanceService demoMaintenanceService;

    public ServCategory(RepoCategory repoCategory, RepoProduct repoProduct,
            DemoProperties demoProperties, DemoMaintenanceService demoMaintenanceService) {
        this.repoCategory = repoCategory;
        this.repoProduct = repoProduct;
        this.demoProperties = demoProperties;
        this.demoMaintenanceService = demoMaintenanceService;
    }

    @Transactional
    public Category createCategory(CategoryRequest request) {
        demoMaintenanceService.purgeExpiredIfDemoMode();
        if (demoProperties.isDemoMode() && repoCategory.countBySeedFalse() >= demoProperties.getMaxDemoRows()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                "Demo limit reached: maximum visitor categories exceeded.");
        }
        String name = request.getName().trim();
        String description = request.getDescription() == null ? "" : request.getDescription().trim();
        Category category = new Category(name, description, false);
        return repoCategory.save(category);
    }

    @Transactional
    public List<Category> getAllCategories() {
        demoMaintenanceService.purgeExpiredIfDemoMode();
        return repoCategory.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public Category getCategoryById(int id) {
        return repoCategory.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    @Transactional
    public Category updateCategory(int id, CategoryRequest request) {
        Category existing = repoCategory.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
        if (existing.isSeed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo seed categories are read-only");
        }
        existing.setName(request.getName().trim());
        existing.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        return repoCategory.save(existing);
    }

    @Transactional
    public void deleteCategory(int id) {
        Category existing = repoCategory.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
        if (existing.isSeed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo seed categories are read-only");
        }
        if (repoProduct.existsByCategoryId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot delete category that is still referenced by products");
        }
        repoCategory.delete(existing);
    }
}
