package com.factorypulse.materials.repository;

import com.factorypulse.materials.entity.RawMaterial;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RawMaterialRepository extends JpaRepository<RawMaterial, Long> {

    Optional<RawMaterial> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from RawMaterial m where m.id = :id")
    Optional<RawMaterial> findByIdForUpdate(@Param("id") Long id);

    List<RawMaterial> findByActiveTrueOrderByNameAsc();

    @Query("select m from RawMaterial m where m.quantityOnHand <= m.reorderLevel and m.active = true order by m.name")
    List<RawMaterial> findLowStock();

    @Query("select count(m) from RawMaterial m where m.quantityOnHand <= m.reorderLevel and m.active = true")
    long countLowStock();

    @Query("""
            select m from RawMaterial m
            where (:search = '' or lower(m.code) like lower(concat('%', :search, '%'))
                   or lower(m.name) like lower(concat('%', :search, '%'))
                   or lower(m.category) like lower(concat('%', :search, '%')))
              and (:supplierId is null or m.supplier.id = :supplierId)
              and (:lowStock = false or m.quantityOnHand <= m.reorderLevel)
            """)
    Page<RawMaterial> filter(@Param("search") String search,
                             @Param("supplierId") Long supplierId,
                             @Param("lowStock") boolean lowStock,
                             Pageable pageable);
}
