package com.factorypulse.materials.dto;

import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.entity.Supplier;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class MaterialDtos {

    private MaterialDtos() {
    }

    public record SupplierResponse(
            Long id, String code, String name, String contactPerson, String email, String phone,
            String address, BigDecimal rating, boolean active
    ) {
        public static SupplierResponse from(Supplier supplier) {
            return new SupplierResponse(supplier.getId(), supplier.getCode(), supplier.getName(),
                    supplier.getContactPerson(), supplier.getEmail(), supplier.getPhone(), supplier.getAddress(),
                    supplier.getRating(), supplier.isActive());
        }
    }

    public record SupplierRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 100) String contactPerson,
            @Email @Size(max = 160) String email,
            @Size(max = 30) String phone,
            @Size(max = 300) String address,
            @DecimalMin("0.0") BigDecimal rating,
            Boolean active
    ) {
    }

    public record RawMaterialResponse(
            Long id,
            String code,
            String name,
            String category,
            String unit,
            BigDecimal quantityOnHand,
            BigDecimal reorderLevel,
            BigDecimal unitCost,
            Long supplierId,
            String supplierName,
            String storageLocation,
            boolean active,
            boolean lowStock
    ) {
        public static RawMaterialResponse from(RawMaterial material) {
            return new RawMaterialResponse(material.getId(), material.getCode(), material.getName(),
                    material.getCategory(), material.getUnit(), material.getQuantityOnHand(),
                    material.getReorderLevel(), material.getUnitCost(),
                    material.getSupplier() == null ? null : material.getSupplier().getId(),
                    material.getSupplier() == null ? null : material.getSupplier().getName(),
                    material.getStorageLocation(), material.isActive(), material.isLowStock());
        }
    }

    public record RawMaterialRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 20) String unit,
            @NotNull @DecimalMin("0.0") BigDecimal quantityOnHand,
            @NotNull @DecimalMin("0.0") BigDecimal reorderLevel,
            @NotNull @DecimalMin("0.0") BigDecimal unitCost,
            Long supplierId,
            @Size(max = 120) String storageLocation,
            Boolean active
    ) {
    }

    public record StockInRequest(
            @NotNull Long materialId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            String reference,
            @Size(max = 500) String notes
    ) {
    }

    public record StockAdjustmentRequest(
            @NotNull Long materialId,
            @NotNull @DecimalMin("0.0") BigDecimal newQuantity,
            @NotBlank @Size(max = 500) String reason
    ) {
    }
}
