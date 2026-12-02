package com.factorypulse.inventory.repository;

import com.factorypulse.inventory.entity.InventoryTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    Page<InventoryTransaction> findByMaterialIdOrderByTransactionTimeDesc(Long materialId, Pageable pageable);

    @Query("""
            select t from InventoryTransaction t
            where (:materialId is null or t.material.id = :materialId)
              and (:type is null or t.type = :type)
              and (:from is null or t.transactionTime >= :from)
              and (:to is null or t.transactionTime <= :to)
            """)
    Page<InventoryTransaction> filter(@Param("materialId") Long materialId,
                                      @Param("type") com.factorypulse.common.enums.TransactionType type,
                                      @Param("from") Instant from,
                                      @Param("to") Instant to,
                                      Pageable pageable);

    @Query("""
            select t.material.id, t.material.code, t.material.name, t.material.unit, coalesce(sum(t.quantity),0)
            from InventoryTransaction t
            where t.type = com.factorypulse.common.enums.TransactionType.CONSUMPTION
              and t.transactionTime between :from and :to
            group by t.material.id, t.material.code, t.material.name, t.material.unit
            order by sum(t.quantity) desc
            """)
    List<Object[]> materialConsumption(@Param("from") Instant from, @Param("to") Instant to);
}
