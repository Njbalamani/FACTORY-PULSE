package com.factorypulse.productionlines.repository;

import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.productionlines.entity.ProductionLine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductionLineRepository extends JpaRepository<ProductionLine, Long> {

    Optional<ProductionLine> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<ProductionLine> findByStatus(LineStatus status);

    @Query("""
            select l from ProductionLine l
            where lower(l.code) like lower(concat('%', :search, '%'))
               or lower(l.name) like lower(concat('%', :search, '%'))
               or lower(coalesce(l.location, '')) like lower(concat('%', :search, '%'))
            """)
    Page<ProductionLine> search(@Param("search") String search, Pageable pageable);
}
