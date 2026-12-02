package com.factorypulse.materials.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.materials.dto.MaterialDtos;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.entity.Supplier;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.materials.repository.SupplierRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MaterialServiceImpl implements MaterialService {

    private final RawMaterialRepository materialRepository;
    private final SupplierRepository supplierRepository;
    private final AuditService auditService;

    public MaterialServiceImpl(RawMaterialRepository materialRepository, SupplierRepository supplierRepository,
                               AuditService auditService) {
        this.materialRepository = materialRepository;
        this.supplierRepository = supplierRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MaterialDtos.RawMaterialResponse> search(String search, Long supplierId, boolean lowStock,
                                                                  Pageable pageable) {
        Page<RawMaterial> page = materialRepository.filter(search == null ? "" : search.trim(), supplierId,
                lowStock, pageable);
        return PageResponse.from(page, MaterialDtos.RawMaterialResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaterialDtos.RawMaterialResponse> lowStock() {
        return materialRepository.findLowStock().stream().map(MaterialDtos.RawMaterialResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MaterialDtos.RawMaterialResponse getMaterial(Long id) {
        return MaterialDtos.RawMaterialResponse.from(findMaterial(id));
    }

    @Override
    @Transactional
    public MaterialDtos.RawMaterialResponse createMaterial(MaterialDtos.RawMaterialRequest request) {
        if (materialRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Material code already exists");
        }
        RawMaterial material = new RawMaterial();
        apply(material, request);
        materialRepository.save(material);
        auditService.record("MATERIAL_CREATE", "RawMaterial", String.valueOf(material.getId()),
                "Created material " + material.getCode());
        return MaterialDtos.RawMaterialResponse.from(material);
    }

    @Override
    @Transactional
    public MaterialDtos.RawMaterialResponse updateMaterial(Long id, MaterialDtos.RawMaterialRequest request) {
        RawMaterial material = findMaterial(id);
        if (!material.getCode().equalsIgnoreCase(request.code())
                && materialRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Material code already exists");
        }
        apply(material, request);
        materialRepository.save(material);
        auditService.record("MATERIAL_UPDATE", "RawMaterial", String.valueOf(id),
                "Updated material " + material.getCode());
        return MaterialDtos.RawMaterialResponse.from(material);
    }

    @Override
    @Transactional
    public void deleteMaterial(Long id) {
        RawMaterial material = findMaterial(id);
        material.setActive(false);
        materialRepository.save(material);
        auditService.record("MATERIAL_DEACTIVATE", "RawMaterial", String.valueOf(id),
                "Deactivated material " + material.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaterialDtos.SupplierResponse> searchSuppliers(String search, Pageable pageable) {
        return supplierRepository.search(search == null ? "" : search.trim(), pageable).stream()
                .map(MaterialDtos.SupplierResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MaterialDtos.SupplierResponse getSupplier(Long id) {
        return MaterialDtos.SupplierResponse.from(findSupplier(id));
    }

    @Override
    @Transactional
    public MaterialDtos.SupplierResponse createSupplier(MaterialDtos.SupplierRequest request) {
        if (supplierRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Supplier code already exists");
        }
        Supplier supplier = new Supplier();
        apply(supplier, request);
        supplierRepository.save(supplier);
        auditService.record("SUPPLIER_CREATE", "Supplier", String.valueOf(supplier.getId()),
                "Created supplier " + supplier.getCode());
        return MaterialDtos.SupplierResponse.from(supplier);
    }

    @Override
    @Transactional
    public MaterialDtos.SupplierResponse updateSupplier(Long id, MaterialDtos.SupplierRequest request) {
        Supplier supplier = findSupplier(id);
        if (!supplier.getCode().equalsIgnoreCase(request.code())
                && supplierRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Supplier code already exists");
        }
        apply(supplier, request);
        supplierRepository.save(supplier);
        auditService.record("SUPPLIER_UPDATE", "Supplier", String.valueOf(id),
                "Updated supplier " + supplier.getCode());
        return MaterialDtos.SupplierResponse.from(supplier);
    }

    @Override
    @Transactional
    public void deleteSupplier(Long id) {
        Supplier supplier = findSupplier(id);
        supplier.setActive(false);
        supplierRepository.save(supplier);
        auditService.record("SUPPLIER_DEACTIVATE", "Supplier", String.valueOf(id),
                "Deactivated supplier " + supplier.getCode());
    }

    private void apply(RawMaterial material, MaterialDtos.RawMaterialRequest request) {
        material.setCode(request.code().trim());
        material.setName(request.name().trim());
        material.setCategory(request.category().trim());
        material.setUnit(request.unit().trim());
        material.setQuantityOnHand(request.quantityOnHand());
        material.setReorderLevel(request.reorderLevel());
        material.setUnitCost(request.unitCost());
        material.setSupplier(request.supplierId() == null ? null : findSupplier(request.supplierId()));
        material.setStorageLocation(request.storageLocation());
        material.setActive(request.active() == null || request.active());
    }

    private void apply(Supplier supplier, MaterialDtos.SupplierRequest request) {
        supplier.setCode(request.code().trim());
        supplier.setName(request.name().trim());
        supplier.setContactPerson(request.contactPerson());
        supplier.setEmail(request.email());
        supplier.setPhone(request.phone());
        supplier.setAddress(request.address());
        supplier.setRating(request.rating() == null ? java.math.BigDecimal.valueOf(4.0) : request.rating());
        supplier.setActive(request.active() == null || request.active());
    }

    private RawMaterial findMaterial(Long id) {
        return materialRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Material", id));
    }

    private Supplier findSupplier(Long id) {
        return supplierRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Supplier", id));
    }
}
