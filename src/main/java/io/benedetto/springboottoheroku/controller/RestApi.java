package io.benedetto.springboottoheroku.controller;

import io.benedetto.springboottoheroku.controller.dto.CategoryRequest;
import io.benedetto.springboottoheroku.controller.dto.ProductRequest;
import io.benedetto.springboottoheroku.controller.dto.UserRequest;
import io.benedetto.springboottoheroku.controller.dto.UserResponse;
import io.benedetto.springboottoheroku.model.Category;
import io.benedetto.springboottoheroku.model.Product;
import io.benedetto.springboottoheroku.service.ServCategory;
import io.benedetto.springboottoheroku.service.ServProduct;
import io.benedetto.springboottoheroku.service.ServUser;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class RestApi {

    private final ServProduct servProduct;
    private final ServCategory servCategory;
    private final ServUser servUser;

    public RestApi(ServProduct servProduct, ServCategory servCategory, ServUser servUser) {
        this.servProduct = servProduct;
        this.servCategory = servCategory;
        this.servUser = servUser;
    }

    // Products
    @PostMapping("/product/createProduct")
    public Product createProduct(@Valid @RequestBody ProductRequest request) {
        return servProduct.createProduct(request);
    }

    @PutMapping("/product/updateProduct/{id}")
    public Product updateProduct(@PathVariable int id, @Valid @RequestBody ProductRequest request) {
        return servProduct.updateProduct(id, request);
    }

    @GetMapping("/product/getAllProducts")
    public List<Product> getAllProducts() {
        return servProduct.getAllProducts();
    }

    @GetMapping("/product/getProductById/{id}")
    public Product getProductById(@PathVariable int id) {
        return servProduct.getProductById(id);
    }

    @DeleteMapping("/product/deleteProduct/{id}")
    public Integer deleteProduct(@PathVariable int id) {
        servProduct.deleteProduct(id);
        return id;
    }

    // Categories
    @PostMapping("/category/createCategory")
    public Category createCategory(@Valid @RequestBody CategoryRequest request) {
        return servCategory.createCategory(request);
    }

    @PutMapping("/category/updateCategory/{id}")
    public Category updateCategory(@PathVariable int id, @Valid @RequestBody CategoryRequest request) {
        return servCategory.updateCategory(id, request);
    }

    @GetMapping("/category/getAllCategories")
    public List<Category> getAllCategories() {
        return servCategory.getAllCategories();
    }

    @GetMapping("/category/getCategoryById/{id}")
    public Category getCategoryById(@PathVariable int id) {
        return servCategory.getCategoryById(id);
    }

    @DeleteMapping("/category/deleteCategory/{id}")
    public Integer deleteCategory(@PathVariable int id) {
        servCategory.deleteCategory(id);
        return id;
    }

    // Users (ROLE_ADMIN only)
    @PostMapping("/user/createUser")
    public UserResponse createUser(@Valid @RequestBody UserRequest request) {
        return servUser.createUser(request);
    }

    @PutMapping("/user/updateUser/{id}")
    public UserResponse updateUser(@PathVariable int id, @Valid @RequestBody UserRequest request) {
        return servUser.updateUser(id, request);
    }

    @GetMapping("/user/getAllUsers")
    public List<UserResponse> getAllUsers() {
        return servUser.getAllUsers();
    }

    @GetMapping("/user/getUserById/{id}")
    public UserResponse getUserById(@PathVariable int id) {
        return servUser.getUserById(id);
    }

    @DeleteMapping("/user/deleteUser/{id}")
    public Integer deleteUser(@PathVariable int id) {
        servUser.deleteUser(id);
        return id;
    }
}
