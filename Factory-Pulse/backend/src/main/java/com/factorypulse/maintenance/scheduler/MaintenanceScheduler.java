package com.factorypulse.maintenance.scheduler;

import com.factorypulse.maintenance.service.MaintenanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);

    private final MaintenanceService maintenanceService;

    public MaintenanceScheduler(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @Scheduled(cron = "${app.maintenance.overdue-cron:0 0 6 * * *}")
    public void markOverdueOrders() {
        int count = maintenanceService.markOverdue();
        if (count > 0) {
            log.info("Marked {} maintenance orders as overdue", count);
        }
    }
}
