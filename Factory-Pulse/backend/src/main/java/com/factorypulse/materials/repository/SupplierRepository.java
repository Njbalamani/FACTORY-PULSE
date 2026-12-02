package com.factorypulse.materials.repository;

import com.factorypulse.materials.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Optional<Supplier> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Query("""
            select s from Supplier s
            where lower(s.code) like lower(concat('%', :search, '%'))
               or lower(s.name) like lower(concat('%', :search, '%'))
               or lower(coalesce(s.contactPerson, '')) like lower(concat('%', :search, '%'))
            """)
    Page<Supplier> search(@Param("search") String search, Pageable pageable);
}
