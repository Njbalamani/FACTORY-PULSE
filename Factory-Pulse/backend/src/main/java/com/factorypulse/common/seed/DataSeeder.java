package com.factorypulse.common.seed;

import com.factorypulse.common.config.AppProperties;
import com.factorypulse.common.enums.AttendanceStatus;
import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.common.enums.DefectCategory;
import com.factorypulse.common.enums.DowntimeCategory;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.InspectionType;
import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.Permission;
import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.enums.ScheduleStatus;
import com.factorypulse.common.enums.ShiftStatus;
import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.employees.entity.Department;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.DepartmentRepository;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.inventory.entity.InventoryTransaction;
import com.factorypulse.inventory.repository.InventoryTransactionRepository;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.entity.MachineDowntime;
import com.factorypulse.machines.repository.MachineDowntimeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.maintenance.entity.MaintenanceOrder;
import com.factorypulse.maintenance.repository.MaintenanceOrderRepository;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.entity.Supplier;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.materials.repository.SupplierRepository;
import com.factorypulse.notifications.entity.Notification;
import com.factorypulse.notifications.repository.NotificationRepository;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.entity.ProductionPlan;
import com.factorypulse.production.entity.ProductionSchedule;
import com.factorypulse.production.repository.ProductRepository;
import com.factorypulse.production.repository.ProductionPlanRepository;
import com.factorypulse.production.repository.ProductionScheduleRepository;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.entity.ProductionLog;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.quality.entity.CorrectiveAction;
import com.factorypulse.quality.entity.Inspection;
import com.factorypulse.quality.entity.InspectionResult;
import com.factorypulse.quality.entity.QualityParameter;
import com.factorypulse.quality.repository.CorrectiveActionRepository;
import com.factorypulse.quality.repository.InspectionRepository;
import com.factorypulse.quality.repository.InspectionResultRepository;
import com.factorypulse.quality.repository.QualityParameterRepository;
import com.factorypulse.shifts.entity.Attendance;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.entity.ShiftSchedule;
import com.factorypulse.shifts.repository.AttendanceRepository;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.shifts.repository.ShiftScheduleRepository;
import com.factorypulse.users.entity.Role;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.RoleRepository;
import com.factorypulse.users.repository.UserRepository;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.entity.WorkOrderMaterial;
import com.factorypulse.workorders.repository.WorkOrderMaterialRepository;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftRepository shiftRepository;
    private final ShiftScheduleRepository shiftScheduleRepository;
    private final AttendanceRepository attendanceRepository;
    private final SupplierRepository supplierRepository;
    private final RawMaterialRepository rawMaterialRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final ProductRepository productRepository;
    private final QualityParameterRepository qualityParameterRepository;
    private final ProductionLineRepository lineRepository;
    private final MachineRepository machineRepository;
    private final MachineDowntimeRepository downtimeRepository;
    private final MaintenanceOrderRepository maintenanceRepository;
    private final ProductionPlanRepository planRepository;
    private final ProductionScheduleRepository scheduleRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderMaterialRepository workOrderMaterialRepository;
    private final ProductionLogRepository productionLogRepository;
    private final InspectionRepository inspectionRepository;
    private final InspectionResultRepository inspectionResultRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;

    public DataSeeder(RoleRepository roleRepository, UserRepository userRepository,
                      DepartmentRepository departmentRepository, EmployeeRepository employeeRepository,
                      ShiftRepository shiftRepository, ShiftScheduleRepository shiftScheduleRepository,
                      AttendanceRepository attendanceRepository, SupplierRepository supplierRepository,
                      RawMaterialRepository rawMaterialRepository,
                      InventoryTransactionRepository inventoryTransactionRepository,
                      ProductRepository productRepository, QualityParameterRepository qualityParameterRepository,
                      ProductionLineRepository lineRepository, MachineRepository machineRepository,
                      MachineDowntimeRepository downtimeRepository, MaintenanceOrderRepository maintenanceRepository,
                      ProductionPlanRepository planRepository, ProductionScheduleRepository scheduleRepository,
                      WorkOrderRepository workOrderRepository,
                      WorkOrderMaterialRepository workOrderMaterialRepository,
                      ProductionLogRepository productionLogRepository, InspectionRepository inspectionRepository,
                      InspectionResultRepository inspectionResultRepository,
                      CorrectiveActionRepository correctiveActionRepository,
                      NotificationRepository notificationRepository, PasswordEncoder passwordEncoder,
                      AppProperties properties) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.shiftRepository = shiftRepository;
        this.shiftScheduleRepository = shiftScheduleRepository;
        this.attendanceRepository = attendanceRepository;
        this.supplierRepository = supplierRepository;
        this.rawMaterialRepository = rawMaterialRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.productRepository = productRepository;
        this.qualityParameterRepository = qualityParameterRepository;
        this.lineRepository = lineRepository;
        this.machineRepository = machineRepository;
        this.downtimeRepository = downtimeRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.planRepository = planRepository;
        this.scheduleRepository = scheduleRepository;
        this.workOrderRepository = workOrderRepository;
        this.workOrderMaterialRepository = workOrderMaterialRepository;
        this.productionLogRepository = productionLogRepository;
        this.inspectionRepository = inspectionRepository;
        this.inspectionResultRepository = inspectionResultRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!properties.getSeed().isEnabled()) {
            return;
        }
        if (userRepository.count() > 0) {
            log.info("FactoryPulse seed data already present; skipping");
            return;
        }
        LocalDate today = LocalDate.now();
        Instant now = Instant.now();

        Role adminRole = role(RoleName.ADMIN, "System administrator",
                Set.of(Permission.values()));
        Role managerRole = role(RoleName.PRODUCTION_MANAGER, "Production manager", perms(
                Permission.USER_READ, Permission.EMPLOYEE_READ, Permission.EMPLOYEE_WRITE,
                Permission.DEPARTMENT_READ, Permission.DEPARTMENT_WRITE, Permission.PRODUCTION_READ,
                Permission.PRODUCTION_WRITE, Permission.WORK_ORDER_READ, Permission.WORK_ORDER_WRITE,
                Permission.MACHINE_READ, Permission.LINE_READ, Permission.LINE_WRITE, Permission.INVENTORY_READ,
                Permission.SUPPLIER_READ, Permission.QUALITY_READ, Permission.MAINTENANCE_READ,
                Permission.SHIFT_READ, Permission.SHIFT_WRITE, Permission.ATTENDANCE_READ,
                Permission.ANALYTICS_READ, Permission.NOTIFICATION_READ, Permission.AUDIT_READ));
        Role supervisorRole = role(RoleName.FACTORY_SUPERVISOR, "Factory supervisor", perms(
                Permission.EMPLOYEE_READ, Permission.DEPARTMENT_READ, Permission.PRODUCTION_READ,
                Permission.PRODUCTION_WRITE, Permission.WORK_ORDER_READ, Permission.WORK_ORDER_WRITE,
                Permission.MACHINE_READ, Permission.LINE_READ, Permission.LINE_WRITE, Permission.INVENTORY_READ,
                Permission.QUALITY_READ, Permission.MAINTENANCE_READ, Permission.SHIFT_READ,
                Permission.SHIFT_WRITE, Permission.ATTENDANCE_READ, Permission.ATTENDANCE_WRITE,
                Permission.ANALYTICS_READ, Permission.NOTIFICATION_READ));
        Role qualityRole = role(RoleName.QUALITY_INSPECTOR, "Quality inspector", perms(
                Permission.EMPLOYEE_READ, Permission.PRODUCTION_READ, Permission.WORK_ORDER_READ,
                Permission.MACHINE_READ, Permission.LINE_READ, Permission.INVENTORY_READ, Permission.QUALITY_READ,
                Permission.QUALITY_WRITE, Permission.ANALYTICS_READ, Permission.NOTIFICATION_READ));
        Role maintenanceRole = role(RoleName.MAINTENANCE_ENGINEER, "Maintenance engineer", perms(
                Permission.EMPLOYEE_READ, Permission.PRODUCTION_READ, Permission.WORK_ORDER_READ,
                Permission.MACHINE_READ, Permission.MACHINE_WRITE, Permission.LINE_READ, Permission.INVENTORY_READ,
                Permission.MAINTENANCE_READ, Permission.MAINTENANCE_WRITE, Permission.ANALYTICS_READ,
                Permission.NOTIFICATION_READ));
        Role warehouseRole = role(RoleName.WAREHOUSE_MANAGER, "Warehouse manager", perms(
                Permission.EMPLOYEE_READ, Permission.PRODUCTION_READ, Permission.WORK_ORDER_READ,
                Permission.MACHINE_READ, Permission.LINE_READ, Permission.INVENTORY_READ,
                Permission.INVENTORY_WRITE, Permission.SUPPLIER_READ, Permission.SUPPLIER_WRITE,
                Permission.ANALYTICS_READ, Permission.NOTIFICATION_READ));
        Role operatorRole = role(RoleName.PRODUCTION_OPERATOR, "Production operator", perms(
                Permission.EMPLOYEE_READ, Permission.PRODUCTION_READ, Permission.WORK_ORDER_READ,
                Permission.WORK_ORDER_WRITE, Permission.MACHINE_READ, Permission.LINE_READ,
                Permission.QUALITY_READ, Permission.SHIFT_READ, Permission.ATTENDANCE_READ,
                Permission.ATTENDANCE_WRITE, Permission.NOTIFICATION_READ));

        Shift shiftA = shift("A", "Morning Shift", LocalTime.of(6, 0), LocalTime.of(14, 0));
        Shift shiftB = shift("B", "Afternoon Shift", LocalTime.of(14, 0), LocalTime.of(22, 0));
        Shift shiftC = shift("C", "Night Shift", LocalTime.of(22, 0), LocalTime.of(6, 0));

        Department productionDept = department("PROD", "Production", "Manufacturing operations");
        Department qualityDept = department("QA", "Quality Assurance", "Quality inspection and compliance");
        Department maintenanceDept = department("MNT", "Maintenance", "Equipment reliability and upkeep");
        Department warehouseDept = department("WH", "Warehouse", "Raw materials and inventory");
        Department hrDept = department("HR", "Human Resources", "People operations");

        User admin = user("admin", "Admin@123", "System", "Administrator",
                "admin@factorypulse.local", Set.of(adminRole));
        User manager = user("manager", "Manager@123", "Maya", "Petrov",
                "manager@factorypulse.local", Set.of(managerRole));
        User supervisor = user("supervisor", "Supervisor@123", "Daniel", "Okafor",
                "supervisor@factorypulse.local", Set.of(supervisorRole));
        User qualityUser = user("quality", "Quality@123", "Sofia", "Chen",
                "quality@factorypulse.local", Set.of(qualityRole));
        User maintenanceUser = user("maintenance", "Maintenance@123", "Liam", "Novak",
                "maintenance@factorypulse.local", Set.of(maintenanceRole));
        User warehouseUser = user("warehouse", "Warehouse@123", "Noah", "Silva",
                "warehouse@factorypulse.local", Set.of(warehouseRole));
        User operatorUser = user("operator", "Operator@123", "Ava", "Johnson",
                "operator@factorypulse.local", Set.of(operatorRole));

        Employee adminEmployee = employee("EMP-0001", "System", "Administrator", "admin@factorypulse.local",
                "IT", productionDept, shiftA, admin, today.minusYears(4));
        Employee managerEmployee = employee("EMP-0002", "Maya", "Petrov", "manager@factorypulse.local",
                "Production Manager", productionDept, shiftA, manager, today.minusYears(6));
        Employee supervisorEmployee = employee("EMP-0003", "Daniel", "Okafor", "supervisor@factorypulse.local",
                "Shift Supervisor", productionDept, shiftB, supervisor, today.minusYears(3));
        Employee qualityEmployee = employee("EMP-0004", "Sofia", "Chen", "quality@factorypulse.local",
                "Quality Inspector", qualityDept, shiftA, qualityUser, today.minusYears(5));
        Employee maintenanceEmployee = employee("EMP-0005", "Liam", "Novak", "maintenance@factorypulse.local",
                "Maintenance Engineer", maintenanceDept, shiftC, maintenanceUser, today.minusYears(4));
        Employee warehouseEmployee = employee("EMP-0006", "Noah", "Silva", "warehouse@factorypulse.local",
                "Warehouse Manager", warehouseDept, shiftA, warehouseUser, today.minusYears(2));
        Employee operatorEmployee = employee("EMP-0007", "Ava", "Johnson", "operator@factorypulse.local",
                "Machine Operator", productionDept, shiftB, operatorUser, today.minusYears(1));

        productionDept.setManager(managerEmployee);
        qualityDept.setManager(qualityEmployee);
        maintenanceDept.setManager(maintenanceEmployee);
        warehouseDept.setManager(warehouseEmployee);
        hrDept.setManager(adminEmployee);
        departmentRepository.saveAll(List.of(productionDept, qualityDept, maintenanceDept, warehouseDept, hrDept));

        Supplier steelSupplier = supplier("SUP-001", "Nordic Steel Works", "Erik Hansen",
                "erik@nordicsteel.example", "Oslo, Norway");
        Supplier polymerSupplier = supplier("SUP-002", "Prime Polymers Ltd", "Grace Kim",
                "grace@primepolymers.example", "Busan, South Korea");
        Supplier electronicsSupplier = supplier("SUP-003", "Volt Components", "Ravi Patel",
                "ravi@voltcomponents.example", "Pune, India");
        supplierRepository.saveAll(List.of(steelSupplier, polymerSupplier, electronicsSupplier));

        RawMaterial steel = material("RM-STEEL", "Cold Rolled Steel Sheet", "Metal", "kg",
                bd("4200"), bd("800"), bd("2.35"), steelSupplier, "A-01");
        RawMaterial aluminium = material("RM-ALU", "Aluminium Coil", "Metal", "kg",
                bd("1850"), bd("500"), bd("3.10"), steelSupplier, "A-02");
        RawMaterial polymer = material("RM-POLY", "ABS Polymer Pellets", "Polymer", "kg",
                bd("2600"), bd("600"), bd("1.85"), polymerSupplier, "B-01");
        RawMaterial electronics = material("RM-ELEC", "Control Module", "Electronics", "pcs",
                bd("740"), bd("200"), bd("18.40"), electronicsSupplier, "C-01");
        RawMaterial packaging = material("RM-BOX", "Shipping Carton", "Packaging", "pcs",
                bd("120"), bd("250"), bd("0.95"), polymerSupplier, "D-01");
        RawMaterial lubricant = material("RM-LUBE", "Machine Lubricant", "Consumable", "L",
                bd("310"), bd("100"), bd("6.20"), steelSupplier, "A-03");
        RawMaterial adhesive = material("RM-ADH", "Industrial Adhesive", "Consumable", "L",
                bd("85"), bd("40"), bd("9.80"), polymerSupplier, "B-03");
        RawMaterial bearing = material("RM-BRG", "Precision Bearing", "Component", "pcs",
                bd("1450"), bd("300"), bd("7.40"), electronicsSupplier, "C-02");
        rawMaterialRepository.saveAll(List.of(steel, aluminium, polymer, electronics, packaging, lubricant,
                adhesive, bearing));

        Product widget = product("PRD-100", "Widget X100", "Assembly", "pcs", bd("42"));
        Product gear = product("PRD-200", "Precision Gear G200", "Machined", "pcs", bd("65"));
        Product panel = product("PRD-300", "Control Panel P300", "Electronics", "pcs", bd("120"));
        Product bearingProduct = product("PRD-400", "Bearing Assembly B400", "Assembly", "pcs", bd("38"));
        productRepository.saveAll(List.of(widget, gear, panel, bearingProduct));

        QualityParameter widgetLength = qualityParameter(widget, "Length", "mm", bd("99.5"), bd("100.5"),
                bd("100"), "Caliper");
        QualityParameter widgetWeight = qualityParameter(widget, "Weight", "g", bd("48"), bd("52"),
                bd("50"), "Scale");
        QualityParameter gearDiameter = qualityParameter(gear, "Diameter", "mm", bd("49.9"), bd("50.1"),
                bd("50"), "Micrometer");
        QualityParameter gearHardness = qualityParameter(gear, "Hardness", "HRC", bd("58"), bd("62"),
                bd("60"), "Hardness tester");
        QualityParameter panelVoltage = qualityParameter(panel, "Output Voltage", "V", bd("23.5"), bd("24.5"),
                bd("24"), "Multimeter");
        qualityParameterRepository.saveAll(List.of(widgetLength, widgetWeight, gearDiameter, gearHardness,
                panelVoltage));

        ProductionLine lineA = line("LINE-A", "Assembly Line A", "Building 1 - Bay A", bd("180"),
                LineStatus.ACTIVE, managerEmployee);
        ProductionLine lineB = line("LINE-B", "Machining Line B", "Building 1 - Bay B", bd("120"),
                LineStatus.ACTIVE, supervisorEmployee);
        ProductionLine lineC = line("LINE-C", "Packaging Line C", "Building 2 - Bay C", bd("240"),
                LineStatus.IDLE, supervisorEmployee);
        lineRepository.saveAll(List.of(lineA, lineB, lineC));

        for (int day = 0; day < 3; day++) {
            LocalDate date = today.plusDays(day);
            for (ProductionLine line : List.of(lineA, lineB, lineC)) {
                for (Shift shift : List.of(shiftA, shiftB)) {
                    ShiftSchedule schedule = new ShiftSchedule();
                    schedule.setScheduleDate(date);
                    schedule.setShift(shift);
                    schedule.setProductionLine(line);
                    schedule.setSupervisor(line.getSupervisor());
                    schedule.setStatus(ShiftStatus.PLANNED);
                    shiftScheduleRepository.save(schedule);
                }
            }
        }

        Machine pressA = machine("MC-001", "Hydraulic Press A1", "Press", "Bosch", "HP-450",
                "SN-HP-450-001", lineA, bd("90"), MachineStatus.RUNNING, today.minusDays(40), today.plusDays(50));
        Machine robotA = machine("MC-002", "Assembly Robot A2", "Robot", "KUKA", "KR-16",
                "SN-KR-16-002", lineA, bd("100"), MachineStatus.RUNNING, today.minusDays(35), today.plusDays(55));
        Machine cncB = machine("MC-003", "CNC Milling B1", "CNC", "DMG Mori", "NHX-4000",
                "SN-NHX-4000-003", lineB, bd("60"), MachineStatus.RUNNING, today.minusDays(70), today.plusDays(20));
        Machine grinderB = machine("MC-004", "Surface Grinder B2", "Grinder", "Okamoto", "SG-64",
                "SN-SG-64-004", lineB, bd("55"), MachineStatus.AVAILABLE, today.minusDays(90), today.plusDays(15));
        Machine labelerC = machine("MC-005", "Label Applicator C1", "Packaging", "Videojet", "LA-200",
                "SN-LA-200-005", lineC, bd("220"), MachineStatus.AVAILABLE, today.minusDays(20), today.plusDays(70));
        Machine palletizerC = machine("MC-006", "Palletizer C2", "Packaging", "ABB", "IRB-660",
                "SN-IRB-660-006", lineC, bd("200"), MachineStatus.BREAKDOWN, today.minusDays(55), today.plusDays(35));
        machineRepository.saveAll(List.of(pressA, robotA, cncB, grinderB, labelerC, palletizerC));

        ProductionPlan planWidget = plan("PLAN-2601", "Widget X100 Weekly Build", widget, lineA, bd("1800"),
                today.minusDays(2), today.plusDays(4), PlanStatus.IN_PROGRESS, managerEmployee);
        ProductionPlan planGear = plan("PLAN-2602", "Gear G200 Machining", gear, lineB, bd("900"),
                today.minusDays(1), today.plusDays(5), PlanStatus.IN_PROGRESS, managerEmployee);
        ProductionPlan planPanel = plan("PLAN-2603", "Control Panel P300 Batch", panel, lineC, bd("600"),
                today, today.plusDays(6), PlanStatus.APPROVED, managerEmployee);
        ProductionPlan planBearing = plan("PLAN-2604", "Bearing B400 Assembly", bearingProduct, lineA, bd("1200"),
                today.minusDays(8), today.minusDays(1), PlanStatus.COMPLETED, managerEmployee);
        planRepository.saveAll(List.of(planWidget, planGear, planPanel, planBearing));

        for (ProductionPlan plan : List.of(planWidget, planGear, planPanel)) {
            for (int day = 0; day < 4; day++) {
                for (Shift shift : List.of(shiftA, shiftB)) {
                    ProductionSchedule schedule = new ProductionSchedule();
                    schedule.setProductionPlan(plan);
                    schedule.setScheduleDate(today.plusDays(day));
                    schedule.setShift(shift);
                    schedule.setProductionLine(plan.getProductionLine());
                    schedule.setPlannedQuantity(plan.getDailyTarget().divide(bd("2"), 3,
                            java.math.RoundingMode.HALF_UP));
                    schedule.setStatus(day == 0 ? ScheduleStatus.IN_PROGRESS : ScheduleStatus.PLANNED);
                    scheduleRepository.save(schedule);
                }
            }
        }

        WorkOrder widgetOrder = workOrder("WO-260101", widget, lineA, planWidget, bd("1000"), bd("320"),
                bd("8"), Priority.HIGH, WorkOrderStatus.IN_PROGRESS, today.minusDays(1), today.plusDays(2),
                now.minusSeconds(4 * 3600), managerEmployee, operatorEmployee, "Priority customer build");
        workOrderRepository.save(widgetOrder);
        allocate(widgetOrder, steel, bd("320"), bd("320"), bd("300"));
        allocate(widgetOrder, packaging, bd("320"), bd("320"), bd("300"));
        allocate(widgetOrder, bearing, bd("640"), bd("640"), bd("600"));

        WorkOrder gearOrder = workOrder("WO-260102", gear, lineB, planGear, bd("600"), bd("150"),
                bd("4"), Priority.MEDIUM, WorkOrderStatus.IN_PROGRESS, today, today.plusDays(3),
                now.minusSeconds(2 * 3600), supervisorEmployee, operatorEmployee, "Normal production run");
        workOrderRepository.save(gearOrder);
        allocate(gearOrder, aluminium, bd("150"), bd("150"), bd("140"));
        allocate(gearOrder, lubricant, bd("20"), bd("20"), bd("18"));

        WorkOrder panelOrder = workOrder("WO-260103", panel, lineC, planPanel, bd("400"), BigDecimal.ZERO,
                BigDecimal.ZERO, Priority.HIGH, WorkOrderStatus.RELEASED, today.plusDays(1), today.plusDays(4),
                null, managerEmployee, operatorEmployee, "Awaiting line release");
        workOrderRepository.save(panelOrder);
        allocate(panelOrder, electronics, bd("400"), bd("400"), BigDecimal.ZERO);
        allocate(panelOrder, packaging, bd("400"), bd("400"), BigDecimal.ZERO);

        WorkOrder bearingOrder = workOrder("WO-260100", bearingProduct, lineA, planBearing, bd("800"),
                bd("790"), bd("10"), Priority.MEDIUM, WorkOrderStatus.COMPLETED, today.minusDays(7),
                today.minusDays(2), today.minusDays(7).atStartOfDay().plusHours(7)
                        .toInstant(java.time.ZoneOffset.UTC),
                managerEmployee, operatorEmployee, "Completed build");
        bearingOrder.setActualEnd(today.minusDays(2).atTime(16, 30).toInstant(java.time.ZoneOffset.UTC));
        workOrderRepository.save(bearingOrder);
        allocate(bearingOrder, bearing, bd("1200"), bd("1200"), bd("1185"));
        allocate(bearingOrder, packaging, bd("800"), bd("800"), bd("790"));

        seedProductionLogs(today, widgetOrder, gearOrder, bearingOrder, shiftA, shiftB, operatorEmployee);
        seedInventories(now, steel, aluminium, polymer, electronics, packaging, lubricant, adhesive, bearing,
                warehouseEmployee);
        seedDowntimeAndMaintenance(today, now, cncB, palletizerC, maintenanceEmployee);
        seedQuality(today, widgetOrder, gearOrder, bearingOrder, widgetLength, widgetWeight, gearDiameter,
                qualityEmployee);
        seedAttendance(today.minusDays(6), today, productionDept, qualityDept, maintenanceDept, warehouseDept,
                shiftA, shiftB, shiftC);
        seedNotifications(manager, supervisor, qualityUser, maintenanceUser, operatorUser, packaging);
        seedAuditGreeting(admin);

        log.info("Seeded FactoryPulse demo data with {} users and 7 employees", userRepository.count());
    }

    private Role role(RoleName name, String description, Set<Permission> permissions) {
        Role role = new Role();
        role.setName(name);
        role.setDescription(description);
        role.setPermissions(new LinkedHashSet<>(permissions));
        return roleRepository.save(role);
    }

    private Set<Permission> perms(Permission... permissions) {
        return new LinkedHashSet<>(List.of(permissions));
    }

    private User user(String username, String password, String firstName, String lastName, String email,
                      Set<Role> roles) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEnabled(true);
        user.setRoles(new LinkedHashSet<>(roles));
        return userRepository.save(user);
    }

    private Department department(String code, String name, String description) {
        Department department = new Department();
        department.setCode(code);
        department.setName(name);
        department.setDescription(description);
        return departmentRepository.save(department);
    }

    private Employee employee(String code, String firstName, String lastName, String email, String designation,
                              Department department, Shift shift, User user, LocalDate hireDate) {
        Employee employee = new Employee();
        employee.setEmployeeCode(code);
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        employee.setEmail(email);
        employee.setPhone("+1-555-010" + code.substring(code.length() - 1));
        employee.setDesignation(designation);
        employee.setDepartment(department);
        employee.setDefaultShift(shift);
        employee.setUser(user);
        employee.setHireDate(hireDate);
        employee.setStatus(com.factorypulse.common.enums.EmployeeStatus.ACTIVE);
        return employeeRepository.save(employee);
    }

    private Shift shift(String code, String name, LocalTime start, LocalTime end) {
        Shift shift = new Shift();
        shift.setCode(code);
        shift.setName(name);
        shift.setStartTime(start);
        shift.setEndTime(end);
        shift.setDescription(name + " production coverage");
        shift.setActive(true);
        return shiftRepository.save(shift);
    }

    private Supplier supplier(String code, String name, String contact, String email, String address) {
        Supplier supplier = new Supplier();
        supplier.setCode(code);
        supplier.setName(name);
        supplier.setContactPerson(contact);
        supplier.setEmail(email);
        supplier.setPhone("+1-800-100-2000");
        supplier.setAddress(address);
        supplier.setRating(bd("4.50"));
        supplier.setActive(true);
        return supplierRepository.save(supplier);
    }

    private RawMaterial material(String code, String name, String category, String unit, BigDecimal quantity,
                                 BigDecimal reorder, BigDecimal cost, Supplier supplier, String location) {
        RawMaterial material = new RawMaterial();
        material.setCode(code);
        material.setName(name);
        material.setCategory(category);
        material.setUnit(unit);
        material.setQuantityOnHand(quantity);
        material.setReorderLevel(reorder);
        material.setUnitCost(cost);
        material.setSupplier(supplier);
        material.setStorageLocation(location);
        material.setActive(true);
        return rawMaterialRepository.save(material);
    }

    private Product product(String code, String name, String category, String unit, BigDecimal cycleTime) {
        Product product = new Product();
        product.setCode(code);
        product.setName(name);
        product.setCategory(category);
        product.setUnit(unit);
        product.setStandardCycleTimeSeconds(cycleTime);
        product.setDescription(name + " manufactured by FactoryPulse demo line");
        product.setActive(true);
        return productRepository.save(product);
    }

    private QualityParameter qualityParameter(Product product, String name, String unit, BigDecimal min,
                                              BigDecimal max, BigDecimal target, String method) {
        QualityParameter parameter = new QualityParameter();
        parameter.setProduct(product);
        parameter.setName(name);
        parameter.setUnit(unit);
        parameter.setMinValue(min);
        parameter.setMaxValue(max);
        parameter.setTargetValue(target);
        parameter.setMethod(method);
        parameter.setActive(true);
        return qualityParameterRepository.save(parameter);
    }

    private ProductionLine line(String code, String name, String location, BigDecimal capacity, LineStatus status,
                                Employee supervisor) {
        ProductionLine line = new ProductionLine();
        line.setCode(code);
        line.setName(name);
        line.setLocation(location);
        line.setCapacityPerHour(capacity);
        line.setStatus(status);
        line.setSupervisor(supervisor);
        line.setDescription(name + " demo production line");
        return lineRepository.save(line);
    }

    private Machine machine(String code, String name, String type, String manufacturer, String model,
                            String serial, ProductionLine line, BigDecimal capacity, MachineStatus status,
                            LocalDate lastMaintenance, LocalDate nextMaintenance) {
        Machine machine = new Machine();
        machine.setCode(code);
        machine.setName(name);
        machine.setType(type);
        machine.setManufacturer(manufacturer);
        machine.setModel(model);
        machine.setSerialNumber(serial);
        machine.setProductionLine(line);
        machine.setCapacityPerHour(capacity);
        machine.setStatus(status);
        machine.setAvailabilityTarget(bd("95"));
        machine.setCommissionedDate(LocalDate.now().minusYears(3));
        machine.setLastMaintenanceDate(lastMaintenance);
        machine.setNextMaintenanceDate(nextMaintenance);
        machine.setNotes("Demo machine for FactoryPulse");
        return machineRepository.save(machine);
    }

    private ProductionPlan plan(String code, String name, Product product, ProductionLine line, BigDecimal quantity,
                                LocalDate start, LocalDate end, PlanStatus status, Employee manager) {
        ProductionPlan plan = new ProductionPlan();
        plan.setPlanCode(code);
        plan.setName(name);
        plan.setProduct(product);
        plan.setProductionLine(line);
        plan.setPlannedQuantity(quantity);
        plan.setStartDate(start);
        plan.setEndDate(end);
        plan.setStatus(status);
        plan.setManager(manager);
        plan.setNotes("Seeded production plan");
        return planRepository.save(plan);
    }

    private WorkOrder workOrder(String number, Product product, ProductionLine line, ProductionPlan plan,
                                BigDecimal planned, BigDecimal completed, BigDecimal rejected, Priority priority,
                                WorkOrderStatus status, LocalDate start, LocalDate end, Instant actualStart,
                                Employee supervisor, Employee operator, String notes) {
        WorkOrder order = new WorkOrder();
        order.setOrderNumber(number);
        order.setProduct(product);
        order.setProductionLine(line);
        order.setProductionPlan(plan);
        order.setPlannedQuantity(planned);
        order.setCompletedQuantity(completed);
        order.setRejectedQuantity(rejected);
        order.setPriority(priority);
        order.setStatus(status);
        order.setPlannedStart(start);
        order.setPlannedEnd(end);
        order.setActualStart(actualStart);
        order.setSupervisor(supervisor);
        order.setOperator(operator);
        order.setNotes(notes);
        return workOrderRepository.save(order);
    }

    private void allocate(WorkOrder order, RawMaterial material, BigDecimal required, BigDecimal allocated,
                          BigDecimal consumed) {
        WorkOrderMaterial allocation = new WorkOrderMaterial();
        allocation.setWorkOrder(order);
        allocation.setMaterial(material);
        allocation.setRequiredQuantity(required);
        allocation.setAllocatedQuantity(allocated);
        allocation.setConsumedQuantity(consumed);
        workOrderMaterialRepository.save(allocation);
    }

    private void seedProductionLogs(LocalDate today, WorkOrder widgetOrder, WorkOrder gearOrder,
                                    WorkOrder bearingOrder, Shift shiftA, Shift shiftB, Employee operator) {
        List<ProductionLog> logs = new ArrayList<>();
        for (int day = 1; day <= 10; day++) {
            LocalDate date = today.minusDays(day);
            WorkOrder order = day <= 5 ? widgetOrder : gearOrder;
            ProductionLog log = new ProductionLog();
            log.setWorkOrder(order);
            log.setProductionLine(order.getProductionLine());
            log.setShift(day % 2 == 0 ? shiftA : shiftB);
            log.setProductionDate(date);
            log.setQuantityProduced(BigDecimal.valueOf(45 + (day * 7) % 25));
            log.setQuantityRejected(BigDecimal.valueOf(day % 6 == 0 ? 4 : 1));
            log.setSource(ProductionSource.SIMULATED);
            log.setProductionSpeed(BigDecimal.valueOf(68 + day));
            log.setRecordedAt(date.atTime(15, 30).toInstant(java.time.ZoneOffset.UTC));
            log.setRecordedBy(operator);
            logs.add(log);
        }
        for (int day = 1; day <= 6; day++) {
            LocalDate date = today.minusDays(day + 8);
            ProductionLog log = new ProductionLog();
            log.setWorkOrder(bearingOrder);
            log.setProductionLine(bearingOrder.getProductionLine());
            log.setShift(shiftA);
            log.setProductionDate(date);
            log.setQuantityProduced(BigDecimal.valueOf(90 + day * 5));
            log.setQuantityRejected(BigDecimal.valueOf(day == 3 ? 3 : 1));
            log.setSource(ProductionSource.SIMULATED);
            log.setProductionSpeed(BigDecimal.valueOf(72 + day));
            log.setRecordedAt(date.atTime(11, 0).toInstant(java.time.ZoneOffset.UTC));
            log.setRecordedBy(operator);
            logs.add(log);
        }
        productionLogRepository.saveAll(logs);
    }

    private void seedInventories(Instant now, RawMaterial steel, RawMaterial aluminium, RawMaterial polymer,
                                 RawMaterial electronics, RawMaterial packaging, RawMaterial lubricant,
                                 RawMaterial adhesive, RawMaterial bearing, Employee warehouse) {
        List<InventoryTransaction> transactions = new ArrayList<>();
        transactions.add(inventory(steel, TransactionType.STOCK_IN, bd("1000"), bd("3200"), bd("4200"), now.minusSeconds(86400L * 12),
                warehouse, "Opening stock receipt"));
        transactions.add(inventory(aluminium, TransactionType.STOCK_IN, bd("650"), bd("1200"), bd("1850"), now.minusSeconds(86400L * 10),
                warehouse, "Supplier delivery"));
        transactions.add(inventory(polymer, TransactionType.STOCK_IN, bd("900"), bd("1700"), bd("2600"), now.minusSeconds(86400L * 9),
                warehouse, "Supplier delivery"));
        transactions.add(inventory(electronics, TransactionType.STOCK_IN, bd("300"), bd("440"), bd("740"), now.minusSeconds(86400L * 8),
                warehouse, "Import shipment"));
        transactions.add(inventory(packaging, TransactionType.STOCK_IN, bd("500"), bd("620"), bd("120"), now.minusSeconds(86400L * 7),
                warehouse, "Packaging stock receipt"));
        transactions.add(inventory(lubricant, TransactionType.STOCK_IN, bd("150"), bd("160"), bd("310"), now.minusSeconds(86400L * 6),
                warehouse, "Maintenance supplies"));
        transactions.add(inventory(adhesive, TransactionType.STOCK_IN, bd("50"), bd("35"), bd("85"), now.minusSeconds(86400L * 5),
                warehouse, "Adhesive restock"));
        transactions.add(inventory(bearing, TransactionType.STOCK_IN, bd("600"), bd("850"), bd("1450"), now.minusSeconds(86400L * 4),
                warehouse, "Bearing receipt"));
        transactions.add(inventory(steel, TransactionType.CONSUMPTION, bd("300"), bd("4500"), bd("4200"), now.minusSeconds(86400L * 2),
                warehouse, "WO-260101 material issue"));
        transactions.add(inventory(bearing, TransactionType.CONSUMPTION, bd("600"), bd("2050"), bd("1450"), now.minusSeconds(86400L * 2),
                warehouse, "WO-260101 material issue"));
        transactions.add(inventory(aluminium, TransactionType.CONSUMPTION, bd("140"), bd("1990"), bd("1850"), now.minusSeconds(86400L),
                warehouse, "WO-260102 material issue"));
        transactions.add(inventory(packaging, TransactionType.ADJUSTMENT, bd("80"), bd("200"), bd("120"), now.minusSeconds(3600L * 5),
                warehouse, "Cycle count adjustment - low stock"));
        inventoryTransactionRepository.saveAll(transactions);
    }

    private InventoryTransaction inventory(RawMaterial material, TransactionType type, BigDecimal quantity,
                                           BigDecimal before, BigDecimal after, Instant time, Employee employee,
                                           String notes) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setMaterial(material);
        transaction.setType(type);
        transaction.setQuantity(quantity);
        transaction.setQuantityBefore(before);
        transaction.setQuantityAfter(after);
        transaction.setReferenceType("SEED");
        transaction.setReferenceId("SEED-DATA");
        transaction.setPerformedBy(employee.getFullName());
        transaction.setTransactionTime(time);
        transaction.setEmployee(employee);
        transaction.setNotes(notes);
        return transaction;
    }

    private void seedDowntimeAndMaintenance(LocalDate today, Instant now, Machine cnc, Machine palletizer,
                                            Employee maintenance) {
        MachineDowntime closed = new MachineDowntime();
        closed.setMachine(cnc);
        closed.setReason("Scheduled spindle inspection");
        closed.setCategory(DowntimeCategory.PLANNED);
        closed.setStartTime(now.minusSeconds(86400L + 5400));
        closed.setEndTime(now.minusSeconds(86400L + 1800));
        closed.setDurationMinutes(60L);
        closed.setReportedBy(maintenance);
        closed.setNotes("Planned preventive maintenance");
        downtimeRepository.save(closed);

        MachineDowntime open = new MachineDowntime();
        open.setMachine(palletizer);
        open.setReason("Pallet gripper hydraulic leak");
        open.setCategory(DowntimeCategory.UNPLANNED);
        open.setStartTime(now.minusSeconds(7200));
        open.setReportedBy(maintenance);
        open.setNotes("Breakdown reported by night shift");
        downtimeRepository.save(open);

        MaintenanceOrder preventive = new MaintenanceOrder();
        preventive.setOrderNumber("MNT-26001");
        preventive.setMachine(cnc);
        preventive.setType(MaintenanceType.PREVENTIVE);
        preventive.setPriority(Priority.MEDIUM);
        preventive.setStatus(MaintenanceStatus.SCHEDULED);
        preventive.setAssignedTo(maintenance);
        preventive.setDescription("Quarterly CNC calibration and lubrication");
        preventive.setScheduledDate(today.plusDays(2));
        preventive.setNotes("Bring calibration kit");
        maintenanceRepository.save(preventive);

        MaintenanceOrder overdue = new MaintenanceOrder();
        overdue.setOrderNumber("MNT-26002");
        overdue.setMachine(palletizer);
        overdue.setType(MaintenanceType.BREAKDOWN);
        overdue.setPriority(Priority.URGENT);
        overdue.setStatus(MaintenanceStatus.IN_PROGRESS);
        overdue.setAssignedTo(maintenance);
        overdue.setDescription("Repair palletizer gripper hydraulic leak");
        overdue.setScheduledDate(today.minusDays(1));
        overdue.setStartedAt(now.minusSeconds(7000));
        overdue.setNotes("Open breakdown maintenance");
        maintenanceRepository.save(overdue);

        MaintenanceOrder completed = new MaintenanceOrder();
        completed.setOrderNumber("MNT-26003");
        completed.setMachine(cnc);
        completed.setType(MaintenanceType.PREVENTIVE);
        completed.setPriority(Priority.LOW);
        completed.setStatus(MaintenanceStatus.COMPLETED);
        completed.setAssignedTo(maintenance);
        completed.setDescription("Replace CNC coolant filter");
        completed.setScheduledDate(today.minusDays(8));
        completed.setStartedAt(today.minusDays(8).atTime(9, 0).toInstant(java.time.ZoneOffset.UTC));
        completed.setCompletedAt(today.minusDays(8).atTime(10, 15).toInstant(java.time.ZoneOffset.UTC));
        completed.setDowntimeMinutes(75L);
        completed.setCost(bd("240.00"));
        completed.setResolution("Filter replaced and coolant flow verified");
        maintenanceRepository.save(completed);
    }

    private void seedQuality(LocalDate today, WorkOrder widgetOrder, WorkOrder gearOrder, WorkOrder bearingOrder,
                             QualityParameter widgetLength, QualityParameter widgetWeight,
                             QualityParameter gearDiameter, Employee inspector) {
        Inspection passed = inspection("INS-26001", widgetOrder, widgetOrder.getProduct(), inspector,
                InspectionType.IN_PROCESS, today.minusDays(1), InspectionStatus.PASSED, 20,
                BigDecimal.ZERO, null, "In-process sample passed");
        inspectionRepository.save(passed);
        inspectionResultRepository.save(result(passed, widgetLength, bd("100.1"), true));
        inspectionResultRepository.save(result(passed, widgetWeight, bd("49.8"), true));

        Inspection failed = inspection("INS-26002", gearOrder, gearOrder.getProduct(), inspector,
                InspectionType.FINAL, today, InspectionStatus.FAILED, 30, bd("6"), DefectCategory.DIMENSIONAL,
                "Outer diameter drifted above tolerance");
        inspectionRepository.save(failed);
        inspectionResultRepository.save(result(failed, gearDiameter, bd("50.22"), false));

        Inspection passedBearing = inspection("INS-26003", bearingOrder, bearingOrder.getProduct(), inspector,
                InspectionType.FINAL, today.minusDays(2), InspectionStatus.PASSED, 40, BigDecimal.ZERO, null,
                "Final build passed");
        inspectionRepository.save(passedBearing);

        Inspection pending = inspection("INS-26004", widgetOrder, widgetOrder.getProduct(), inspector,
                InspectionType.FINAL, today.plusDays(1), InspectionStatus.SCHEDULED, 25, BigDecimal.ZERO, null,
                "Final inspection scheduled");
        inspectionRepository.save(pending);

        CorrectiveAction action = new CorrectiveAction();
        action.setInspection(failed);
        action.setDescription("Recalibrate CNC tool offset and re-inspect affected gear batch");
        action.setRootCause("Tool wear exceeded replacement threshold");
        action.setAssignedTo(inspector);
        action.setDueDate(today.plusDays(3));
        action.setStatus(CorrectiveActionStatus.IN_PROGRESS);
        correctiveActionRepository.save(action);
    }

    private Inspection inspection(String number, WorkOrder order, Product product, Employee inspector,
                                  InspectionType type, LocalDate date, InspectionStatus status, int sampleSize,
                                  BigDecimal rejected, DefectCategory defect, String notes) {
        Inspection inspection = new Inspection();
        inspection.setInspectionNumber(number);
        inspection.setWorkOrder(order);
        inspection.setProduct(product);
        inspection.setInspector(inspector);
        inspection.setType(type);
        inspection.setScheduledDate(date);
        inspection.setInspectedAt(status == InspectionStatus.PASSED || status == InspectionStatus.FAILED
                ? date.atTime(14, 0).toInstant(java.time.ZoneOffset.UTC) : null);
        inspection.setStatus(status);
        inspection.setSampleSize(sampleSize);
        inspection.setRejectedQuantity(rejected);
        inspection.setDefectCategory(defect);
        inspection.setNotes(notes);
        return inspection;
    }

    private InspectionResult result(Inspection inspection, QualityParameter parameter, BigDecimal value,
                                    boolean passed) {
        InspectionResult result = new InspectionResult();
        result.setInspection(inspection);
        result.setParameter(parameter);
        result.setMeasuredValue(value);
        result.setPassed(passed);
        result.setNotes(passed ? "Within tolerance" : "Outside tolerance");
        return result;
    }

    private void seedAttendance(LocalDate from, LocalDate to, Department production, Department quality,
                                Department maintenance, Department warehouse, Shift shiftA, Shift shiftB,
                                Shift shiftC) {
        List<Employee> employees = employeeRepository.findAll();
        List<Attendance> records = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            for (int i = 0; i < employees.size(); i++) {
                Employee employee = employees.get(i);
                Attendance attendance = new Attendance();
                attendance.setEmployee(employee);
                attendance.setAttendanceDate(date);
                Shift shift = employee.getDefaultShift() == null
                        ? List.of(shiftA, shiftB, shiftC).get(i % 3) : employee.getDefaultShift();
                attendance.setShift(shift);
                AttendanceStatus status = i == 3 && date.getDayOfWeek().getValue() == 3
                        ? AttendanceStatus.ABSENT : (i == 5 && date.getDayOfWeek().getValue() == 5
                        ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
                attendance.setStatus(status);
                if (status != AttendanceStatus.ABSENT) {
                    attendance.setCheckIn(date.atTime(shift.getStartTime()).toInstant(java.time.ZoneOffset.UTC));
                    attendance.setCheckOut(date.atTime(shift.getEndTime()).toInstant(java.time.ZoneOffset.UTC));
                }
                attendance.setOvertimeHours(i % 4 == 0 ? bd("0.50") : BigDecimal.ZERO);
                attendance.setNotes("Seeded attendance");
                records.add(attendance);
            }
        }
        attendanceRepository.saveAll(records);
    }

    private void seedNotifications(User manager, User supervisor, User quality, User maintenance, User operator,
                                   RawMaterial lowStock) {
        notification(manager, "Low stock alert", lowStock.getName() + " is at " + lowStock.getQuantityOnHand()
                + " " + lowStock.getUnit() + ", below reorder level " + lowStock.getReorderLevel() + ".",
                NotificationType.LOW_STOCK, NotificationSeverity.WARNING, "/inventory");
        notification(manager, "Work order target reached", "WO-260100 reached its planned quantity.",
                NotificationType.WORK_ORDER, NotificationSeverity.INFO, "/work-orders");
        notification(supervisor, "Shift handover", "Afternoon shift starts at 14:00. Review line B tool offsets.",
                NotificationType.SHIFT, NotificationSeverity.INFO, "/shifts");
        notification(quality, "Quality failure", "INS-26002 failed dimensional inspection. Corrective action is open.",
                NotificationType.QUALITY_FAILURE, NotificationSeverity.CRITICAL, "/quality");
        notification(maintenance, "Machine breakdown", "Palletizer C2 reported a hydraulic leak.",
                NotificationType.MAINTENANCE_DUE, NotificationSeverity.CRITICAL, "/maintenance");
        notification(operator, "Simulated telemetry enabled", "FactoryPulse is receiving simulated production telemetry.",
                NotificationType.SYSTEM, NotificationSeverity.INFO, "/dashboard");
    }

    private void notification(User recipient, String title, String message, NotificationType type,
                              NotificationSeverity severity, String link) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setSeverity(severity);
        notification.setLink(link);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    private void seedAuditGreeting(User admin) {
        log.debug("Demo administrator account ready: {}", admin.getUsername());
    }

    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}

