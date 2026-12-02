package com.factorypulse.production.entity;

import com.factorypulse.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "products",
        uniqueConstraints = @UniqueConstraint(name = "uk_products_code", columnNames = "code"),
        indexes = {
                @Index(name = "idx_products_code", columnList = "code"),
                @Index(name = "idx_products_name", columnList = "name")
        })
public class Product extends BaseEntity {

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "standard_cycle_time_seconds", precision = 10, scale = 2)
    private BigDecimal standardCycleTimeSeconds;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean active = true;
}
