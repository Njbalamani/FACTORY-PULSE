package com.factorypulse.materials.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.materials.dto.MaterialDtos;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.entity.Supplier;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.materials.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaterialServiceImplTest {

    @Mock private RawMaterialRepository materialRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private AuditService auditService;

    @InjectMocks private MaterialServiceImpl service;

    private RawMaterial material;
    private Supplier supplier;

    @BeforeEach
    void setUp() {
        supplier = new Supplier();
        supplier.setId(9L);
        supplier.setCode("SUP-1");
        supplier.setName("Acme Metals");
        supplier.setActive(true);

        material = new RawMaterial();
        material.setId(1L);
        material.setCode("RM-1");
        material.setName("Steel Sheet");
        material.setCategory("Metal");
        material.setUnit("kg");
        material.setQuantityOnHand(new BigDecimal("100"));
        material.setReorderLevel(new BigDecimal("50"));
        material.setUnitCost(new BigDecimal("2.50"));
        material.setSupplier(supplier);
        material.setStorageLocation("A1");
        material.setActive(true);
    }

    private MaterialDtos.RawMaterialRequest materialRequest(String code, Long supplierId) {
        return new MaterialDtos.RawMaterialRequest("  " + code + "  ", "  Steel Sheet  ", "  Metal  ",
                "  kg  ", new BigDecimal("40"), new BigDecimal("50"), new BigDecimal("2.50"), supplierId,
                "A1", null);
    }

    private MaterialDtos.SupplierRequest supplierRequest(String code, BigDecimal rating) {
        return new MaterialDtos.SupplierRequest("  " + code + "  ", "  Acme Metals  ", "John", "john@acme.test",
                "555-0100", "1 Industrial Way", rating, null);
    }

    @Test
    void createMaterialRejectsDuplicateCode() {
        when(materialRepository.existsByCodeIgnoreCase("  RM-1  ")).thenReturn(true);

        assertThatThrownBy(() -> service.createMaterial(materialRequest("RM-1", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Material code already exists");
        verify(materialRepository, never()).save(any());
    }

    @Test
    void createMaterialPersistsAndResolvesSupplier() {
        when(materialRepository.existsByCodeIgnoreCase(anyString())).thenReturn(false);
        when(supplierRepository.findById(9L)).thenReturn(Optional.of(supplier));

        MaterialDtos.RawMaterialResponse response = service.createMaterial(materialRequest("RM-2", 9L));

        assertThat(response.code()).isEqualTo("RM-2");
        assertThat(response.name()).isEqualTo("Steel Sheet");
        assertThat(response.supplierId()).isEqualTo(9L);
        assertThat(response.supplierName()).isEqualTo("Acme Metals");
        assertThat(response.active()).isTrue();
        assertThat(response.lowStock()).isTrue();
        verify(materialRepository).save(any(RawMaterial.class));
        verify(auditService).record(eq("MATERIAL_CREATE"), eq("RawMaterial"), any(), anyString());
    }

    @Test
    void createMaterialRejectsMissingSupplier() {
        when(materialRepository.existsByCodeIgnoreCase(anyString())).thenReturn(false);
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createMaterial(materialRequest("RM-3", 99L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateMaterialRejectsDuplicateCode() {
        when(materialRepository.findById(1L)).thenReturn(Optional.of(material));
        when(materialRepository.existsByCodeIgnoreCase("  RM-9  ")).thenReturn(true);

        assertThatThrownBy(() -> service.updateMaterial(1L, materialRequest("RM-9", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Material code already exists");
    }

    @Test
    void updateMaterialAllowsCaseOnlyCodeChange() {
        when(materialRepository.findById(1L)).thenReturn(Optional.of(material));

        MaterialDtos.RawMaterialResponse response = service.updateMaterial(1L,
                new MaterialDtos.RawMaterialRequest("rm-1", "Steel Sheet", "Metal", "kg",
                        new BigDecimal("40"), new BigDecimal("50"), new BigDecimal("2.50"), null, "A1", true));

        assertThat(response.code()).isEqualTo("rm-1");
        assertThat(response.lowStock()).isTrue();
        verify(materialRepository).save(material);
        verify(materialRepository, never()).existsByCodeIgnoreCase(anyString());
    }

    @Test
    void deleteMaterialDeactivatesInsteadOfRemoving() {
        when(materialRepository.findById(1L)).thenReturn(Optional.of(material));

        service.deleteMaterial(1L);

        assertThat(material.isActive()).isFalse();
        verify(materialRepository).save(material);
        verify(materialRepository, never()).delete(any());
        verify(auditService).record(eq("MATERIAL_DEACTIVATE"), eq("RawMaterial"), eq("1"), anyString());
    }

    @Test
    void getMissingMaterialThrowsNotFound() {
        when(materialRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMaterial(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void lowStockMapsRepositoryResults() {
        material.setQuantityOnHand(new BigDecimal("10"));
        when(materialRepository.findLowStock()).thenReturn(List.of(material));

        List<MaterialDtos.RawMaterialResponse> result = service.lowStock();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).lowStock()).isTrue();
        assertThat(result.get(0).code()).isEqualTo("RM-1");
    }

    @Test
    void createSupplierRejectsDuplicateCode() {
        when(supplierRepository.existsByCodeIgnoreCase("  SUP-1  ")).thenReturn(true);

        assertThatThrownBy(() -> service.createSupplier(supplierRequest("SUP-1", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Supplier code already exists");
    }

    @Test
    void createSupplierDefaultsRatingAndActive() {
        when(supplierRepository.existsByCodeIgnoreCase(anyString())).thenReturn(false);

        MaterialDtos.SupplierResponse response = service.createSupplier(supplierRequest("SUP-2", null));

        assertThat(response.code()).isEqualTo("SUP-2");
        assertThat(response.rating()).isEqualByComparingTo("4.0");
        assertThat(response.active()).isTrue();
        verify(supplierRepository).save(any(Supplier.class));
        verify(auditService).record(eq("SUPPLIER_CREATE"), eq("Supplier"), any(), anyString());
    }

    @Test
    void updateSupplierRejectsDuplicateCode() {
        when(supplierRepository.findById(9L)).thenReturn(Optional.of(supplier));
        when(supplierRepository.existsByCodeIgnoreCase("  SUP-9  ")).thenReturn(true);

        assertThatThrownBy(() -> service.updateSupplier(9L, supplierRequest("SUP-9", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Supplier code already exists");
    }

    @Test
    void deleteSupplierDeactivates() {
        when(supplierRepository.findById(9L)).thenReturn(Optional.of(supplier));

        service.deleteSupplier(9L);

        assertThat(supplier.isActive()).isFalse();
        verify(supplierRepository).save(supplier);
        verify(auditService).record(eq("SUPPLIER_DEACTIVATE"), eq("Supplier"), eq("9"), anyString());
    }
}
