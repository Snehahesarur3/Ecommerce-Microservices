package com.example.product.product;

import com.example.product.common.ConflictException;
import com.example.product.common.NotFoundException;
import com.example.product.product.ProductDtos.CreateProductRequest;
import com.example.product.product.ProductDtos.PageResponse;
import com.example.product.product.ProductDtos.ProductResponse;
import com.example.product.product.ProductDtos.UpdateProductRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String category, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("id"));
        Page<Product> result = (category == null || category.isBlank())
                ? repository.findAll(pageable)
                : repository.findByCategoryIgnoreCase(category, pageable);
        return PageResponse.from(result.map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(find(id));
    }

    @Transactional
    public ProductResponse create(CreateProductRequest req) {
        if (repository.existsBySku(req.sku())) {
            throw new ConflictException("A product with SKU " + req.sku() + " already exists");
        }
        Product saved = repository.save(new Product(req.sku(), req.name(), req.description(),
                req.category().toUpperCase(), req.price(), req.stockQuantity()));
        return ProductResponse.from(saved);
    }

    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest req) {
        Product product = find(id);
        product.update(req.name(), req.description(), req.category().toUpperCase(), req.price(), req.stockQuantity());
        return ProductResponse.from(product);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Product find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }
}
