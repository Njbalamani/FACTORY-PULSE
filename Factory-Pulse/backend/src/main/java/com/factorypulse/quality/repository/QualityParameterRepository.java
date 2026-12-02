package com.factorypulse.quality.repository;

import com.factorypulse.quality.entity.QualityParameter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface QualityParameterRepository extends JpaRepository<QualityParameter, Long> {

    List<QualityParameter> findByProductIdAndActiveTrue(Long productId);

    List<QualityParameter> findByProductId(Long productId);

    Optional<QualityParameter> findByProductIdAndNameIgnoreCase(Long productId, String name);

    boolean existsByProductIdAndNameIgnoreCase(Long productId, String name);
}
