package com.factorypulse.simulation;

import com.factorypulse.common.config.AppProperties;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.workorders.dto.WorkOrderDtos;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import com.factorypulse.workorders.service.WorkOrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.simulation.enabled", havingValue = "true", matchIfMissing = true)
public class TelemetrySimulator {

    private static final Logger log = LoggerFactory.getLogger(TelemetrySimulator.class);
    private static final String SIMULATED_NOTE = "Simulated telemetry - no hardware connected";

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderService workOrderService;
    private final MachineRepository machineRepository;
    private final AppProperties properties;

    public TelemetrySimulator(WorkOrderRepository workOrderRepository, WorkOrderService workOrderService,
                              MachineRepository machineRepository, AppProperties properties) {
        this.workOrderRepository = workOrderRepository;
        this.workOrderService = workOrderService;
        this.machineRepository = machineRepository;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.simulation.interval-ms:12000}",
            initialDelayString = "${app.simulation.initial-delay-ms:15000}")
    public void generateTelemetry() {
        if (!properties.getSimulation().isEnabled()) {
            return;
        }
        int maxUnits = Math.max(1, properties.getSimulation().getMaxUnitsPerTick());
        for (WorkOrder order : workOrderRepository.findByStatus(WorkOrderStatus.IN_PROGRESS)) {
            try {
                recordSimulatedProduction(order, maxUnits);
            } catch (RuntimeException ex) {
                log.debug("Skipped simulated telemetry for work order {}: {}", order.getOrderNumber(),
                        ex.getMessage());
            }
        }
    }

    private void recordSimulatedProduction(WorkOrder order, int maxUnits) {
        BigDecimal remaining = order.getRemainingQuantity();
        if (remaining.compareTo(BigDecimal.ONE) < 0) {
            return;
        }
        int available = Math.min(maxUnits, remaining.setScale(0, java.math.RoundingMode.DOWN).intValue());
        if (available < 1) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int produced = random.nextInt(1, available + 1);
        int rejected = 0;
        if (random.nextDouble() < 0.08 && produced + 1 <= available) {
            rejected = random.nextInt(1, Math.min(3, available - produced + 1));
        }
        Machine machine = machineRepository.findByProductionLineId(order.getProductionLine().getId()).stream()
                .filter(m -> m.getStatus() == com.factorypulse.common.enums.MachineStatus.RUNNING
                        || m.getStatus() == com.factorypulse.common.enums.MachineStatus.AVAILABLE)
                .findFirst().orElse(null);
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                BigDecimal.valueOf(produced), BigDecimal.valueOf(rejected), null,
                machine == null ? null : machine.getId(), null, SIMULATED_NOTE);
        workOrderService.recordProduction(order.getId(), request, ProductionSource.SIMULATED);
    }
}
