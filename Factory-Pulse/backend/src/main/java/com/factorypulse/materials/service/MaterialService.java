package com.factorypulse.materials.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.materials.dto.MaterialDtos;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MaterialService {

    PageResponse<MaterialDtos.RawMaterialResponse> search(String search, Long supplierId, boolean lowStock,
                                                          Pageable pageable);

    List<MaterialDtos.RawMaterialResponse> lowStock();

    MaterialDtos.RawMaterialResponse getMaterial(Long id);

    MaterialDtos.RawMaterialResponse createMaterial(MaterialDtos.RawMaterialRequest request);

    MaterialDtos.RawMaterialResponse updateMaterial(Long id, MaterialDtos.RawMaterialRequest request);

    void deleteMaterial(Long id);

    List<MaterialDtos.SupplierResponse> searchSuppliers(String search, Pageable pageable);

    MaterialDtos.SupplierResponse getSupplier(Long id);

    MaterialDtos.SupplierResponse createSupplier(MaterialDtos.SupplierRequest request);

    MaterialDtos.SupplierResponse updateSupplier(Long id, MaterialDtos.SupplierRequest request);

    void deleteSupplier(Long id);
}
