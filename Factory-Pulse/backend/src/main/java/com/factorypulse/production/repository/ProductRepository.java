package com.factorypulse.production.repository;

import com.factorypulse.production.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<Product> findByActiveTrueOrderByNameAsc();

    @Query("""
            select p from Product p
            where lower(p.code) like lower(concat('%', :search, '%'))
               or lower(p.name) like lower(concat('%', :search, '%'))
               or lower(p.category) like lower(concat('%', :search, '%'))
            """)
    Page<Product> search(@Param("search") String search, Pageable pageable);
}
