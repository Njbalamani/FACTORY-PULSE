package com.factorypulse.production.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.production.dto.ProductionDtos;
import com.factorypulse.production.service.ProductionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products")
public class ProductController {

    private final ProductionService productionService;

    public ProductController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<PageResponse<ProductionDtos.ProductResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(productionService.searchProducts(search, pageable));
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<List<ProductionDtos.ProductResponse>> active() {
        return ResponseEntity.ok(productionService.activeProducts());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<ProductionDtos.ProductResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(productionService.getProduct(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ProductionDtos.ProductResponse> create(
            @Valid @RequestBody ProductionDtos.ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productionService.createProduct(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ProductionDtos.ProductResponse> update(
            @PathVariable Long id, @Valid @RequestBody ProductionDtos.ProductRequest request) {
        return ResponseEntity.ok(productionService.updateProduct(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        productionService.deleteProduct(id);
        return ResponseEntity.ok(new ApiMessage("Product deactivated"));
    }
}
