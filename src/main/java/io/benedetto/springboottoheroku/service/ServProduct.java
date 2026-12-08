package io.benedetto.springboottoheroku.service;

import io.benedetto.springboottoheroku.config.DemoProperties;
import io.benedetto.springboottoheroku.controller.ApiException;
import io.benedetto.springboottoheroku.controller.dto.ProductRequest;
import io.benedetto.springboottoheroku.model.Category;
import io.benedetto.springboottoheroku.model.Product;
import io.benedetto.springboottoheroku.repository.RepoCategory;
import io.benedetto.springboottoheroku.repository.RepoProduct;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServProduct {

    private final RepoProduct repoProduct;
    private final RepoCategory repoCategory;
    private final DemoProperties demoProperties;
    private final DemoMaintenanceService demoMaintenanceService;

    public ServProduct(RepoProduct repoProduct, RepoCategory repoCategory,
            DemoProperties demoProperties, DemoMaintenanceService demoMaintenanceService) {
        this.repoProduct = repoProduct;
        this.repoCategory = repoCategory;
        this.demoProperties = demoProperties;
        this.demoMaintenanceService = demoMaintenanceService;
    }

    @Transactional
    public Product createProduct(ProductRequest request) {
        validatePriceFinite(request.getPrice());
        demoMaintenanceService.purgeExpiredIfDemoMode();
        if (demoProperties.isDemoMode() && repoProduct.countBySeedFalse() >= demoProperties.getMaxDemoRows()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                "Demo limit reached: maximum visitor products exceeded.");
        }
        Category category = resolveCategory(request.getCategory().getId());
        Product product = new Product(
            request.getName().trim(),
            request.getDescription() == null ? "" : request.getDescription().trim(),
            request.getPrice(),
            request.getQuantity(),
            request.getImage() == null ? "" : request.getImage().trim(),
            category,
            false
        );
        return repoProduct.save(product);
    }

    @Transactional
    public List<Product> getAllProducts() {
        demoMaintenanceService.purgeExpiredIfDemoMode();
        return repoProduct.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public Product getProductById(int id) {
        return repoProduct.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @Transactional
    public Product updateProduct(int id, ProductRequest request) {
        validatePriceFinite(request.getPrice());
        Product existing = repoProduct.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        if (existing.isSeed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo seed products are read-only");
        }
        Category category = resolveCategory(request.getCategory().getId());
        existing.setName(request.getName().trim());
        existing.setDescription(request.getDescription() == null ? "" : request.getDescription().trim());
        existing.setPrice(request.getPrice());
        existing.setQuantity(request.getQuantity());
        existing.setImage(request.getImage() == null ? "" : request.getImage().trim());
        existing.setCategory(category);
        return repoProduct.save(existing);
    }

    @Transactional
    public void deleteProduct(int id) {
        Product existing = repoProduct.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        if (existing.isSeed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo seed products are read-only");
        }
        repoProduct.delete(existing);
    }

    private Category resolveCategory(Integer categoryId) {
        if (categoryId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Category id is required");
        }
        return repoCategory.findById(categoryId)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Category does not exist"));
    }

    private void validatePriceFinite(Double price) {
        if (price == null || !Double.isFinite(price)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Price must be a valid number");
        }
    }
}
