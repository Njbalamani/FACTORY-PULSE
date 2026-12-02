package com.factorypulse.materials.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.materials.dto.MaterialDtos;
import com.factorypulse.materials.service.MaterialService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
@RequestMapping("/api/suppliers")
@Tag(name = "Suppliers")
public class SupplierController {

    private final MaterialService materialService;

    public SupplierController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SUPPLIER_READ')")
    public ResponseEntity<List<MaterialDtos.SupplierResponse>> list(
            @RequestParam(defaultValue = "") String search) {
        Pageable pageable = PageRequest.of(0, 500, Sort.by("name"));
        return ResponseEntity.ok(materialService.searchSuppliers(search, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPLIER_READ')")
    public ResponseEntity<MaterialDtos.SupplierResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(materialService.getSupplier(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SUPPLIER_WRITE')")
    public ResponseEntity<MaterialDtos.SupplierResponse> create(
            @Valid @RequestBody MaterialDtos.SupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(materialService.createSupplier(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPLIER_WRITE')")
    public ResponseEntity<MaterialDtos.SupplierResponse> update(
            @PathVariable Long id, @Valid @RequestBody MaterialDtos.SupplierRequest request) {
        return ResponseEntity.ok(materialService.updateSupplier(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SUPPLIER_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        materialService.deleteSupplier(id);
        return ResponseEntity.ok(new ApiMessage("Supplier deactivated"));
    }
}
