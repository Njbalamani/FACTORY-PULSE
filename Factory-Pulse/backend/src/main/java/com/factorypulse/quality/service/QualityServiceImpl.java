package com.factorypulse.quality.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.common.enums.DefectCategory;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.notifications.service.NotificationService;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.repository.ProductRepository;
import com.factorypulse.quality.dto.QualityDtos;
import com.factorypulse.quality.entity.CorrectiveAction;
import com.factorypulse.quality.entity.Inspection;
import com.factorypulse.quality.entity.InspectionResult;
import com.factorypulse.quality.entity.QualityParameter;
import com.factorypulse.quality.repository.CorrectiveActionRepository;
import com.factorypulse.quality.repository.InspectionRepository;
import com.factorypulse.quality.repository.InspectionResultRepository;
import com.factorypulse.quality.repository.QualityParameterRepository;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class QualityServiceImpl implements QualityService {

    private final QualityParameterRepository parameterRepository;
    private final InspectionRepository inspectionRepository;
    private final InspectionResultRepository resultRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final ProductRepository productRepository;
    private final WorkOrderRepository workOrderRepository;
    private final EmployeeRepository employeeRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public QualityServiceImpl(QualityParameterRepository parameterRepository,
                              InspectionRepository inspectionRepository,
                              InspectionResultRepository resultRepository,
                              CorrectiveActionRepository correctiveActionRepository,
                              ProductRepository productRepository, WorkOrderRepository workOrderRepository,
                              EmployeeRepository employeeRepository, NotificationService notificationService,
                              AuditService auditService) {
        this.parameterRepository = parameterRepository;
        this.inspectionRepository = inspectionRepository;
        this.resultRepository = resultRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.productRepository = productRepository;
        this.workOrderRepository = workOrderRepository;
        this.employeeRepository = employeeRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QualityDtos.ParameterResponse> parameters(Long productId) {
        return parameterRepository.findByProductId(productId).stream()
                .map(QualityDtos.ParameterResponse::from).toList();
    }

    @Override
    @Transactional
    public QualityDtos.ParameterResponse createParameter(QualityDtos.ParameterRequest request) {
        if (parameterRepository.existsByProductIdAndNameIgnoreCase(request.productId(), request.name())) {
            throw new BusinessException("A quality parameter with this name already exists for the product");
        }
        validateParameterRange(request.minValue(), request.maxValue());
        QualityParameter parameter = new QualityParameter();
        apply(parameter, request);
        parameterRepository.save(parameter);
        auditService.record("QUALITY_PARAMETER_CREATE", "QualityParameter", String.valueOf(parameter.getId()),
                "Created quality parameter " + parameter.getName());
        return QualityDtos.ParameterResponse.from(parameter);
    }

    @Override
    @Transactional
    public QualityDtos.ParameterResponse updateParameter(Long id, QualityDtos.ParameterRequest request) {
        QualityParameter parameter = parameterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quality parameter", id));
        if (!parameter.getName().equalsIgnoreCase(request.name())
                && parameterRepository.existsByProductIdAndNameIgnoreCase(request.productId(), request.name())) {
            throw new BusinessException("A quality parameter with this name already exists for the product");
        }
        validateParameterRange(request.minValue(), request.maxValue());
        apply(parameter, request);
        parameterRepository.save(parameter);
        auditService.record("QUALITY_PARAMETER_UPDATE", "QualityParameter", String.valueOf(id),
                "Updated quality parameter " + parameter.getName());
        return QualityDtos.ParameterResponse.from(parameter);
    }

    @Override
    @Transactional
    public void deleteParameter(Long id) {
        QualityParameter parameter = parameterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quality parameter", id));
        parameter.setActive(false);
        parameterRepository.save(parameter);
        auditService.record("QUALITY_PARAMETER_DEACTIVATE", "QualityParameter", String.valueOf(id),
                "Deactivated quality parameter " + parameter.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QualityDtos.InspectionResponse> inspections(String search, InspectionStatus status,
                                                                     Long workOrderId, LocalDate from, LocalDate to,
                                                                     Pageable pageable) {
        Page<Inspection> page = inspectionRepository.filter(search == null ? "" : search.trim(), status,
                workOrderId, from, to, pageable);
        return PageResponse.from(page, inspection ->
                QualityDtos.InspectionResponse.from(inspection,
                        resultRepository.findByInspectionId(inspection.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public QualityDtos.InspectionResponse getInspection(Long id) {
        Inspection inspection = findInspection(id);
        return QualityDtos.InspectionResponse.from(inspection,
                resultRepository.findByInspectionId(inspection.getId()));
    }

    @Override
    @Transactional
    public QualityDtos.InspectionResponse schedule(QualityDtos.InspectionRequest request) {
        if (request.sampleSize() <= 0) {
            throw new BusinessException("Sample size must be greater than zero");
        }
        WorkOrder order = request.workOrderId() == null ? null : workOrderRepository.findById(request.workOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Work order", request.workOrderId()));
        Product product = order == null
                ? productRepository.findById(request.productId() == null ? -1 : request.productId())
                .orElseThrow(() -> new BusinessException("A product or work order is required"))
                : order.getProduct();
        Inspection inspection = new Inspection();
        inspection.setInspectionNumber(generateNumber());
        inspection.setWorkOrder(order);
        inspection.setProduct(product);
        inspection.setInspector(request.inspectorId() == null ? null
                : employeeRepository.findById(request.inspectorId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.inspectorId())));
        inspection.setType(request.type());
        inspection.setScheduledDate(request.scheduledDate());
        inspection.setSampleSize(request.sampleSize());
        inspection.setNotes(request.notes());
        inspection.setStatus(InspectionStatus.SCHEDULED);
        inspectionRepository.save(inspection);
        auditService.record("INSPECTION_SCHEDULE", "Inspection", String.valueOf(inspection.getId()),
                "Scheduled inspection " + inspection.getInspectionNumber());
        return QualityDtos.InspectionResponse.from(inspection, List.of());
    }

    @Override
    @Transactional
    public QualityDtos.InspectionResponse recordResult(Long inspectionId,
                                                        QualityDtos.RecordResultRequest request) {
        Inspection inspection = findInspection(inspectionId);
        if (inspection.getStatus() == InspectionStatus.PASSED || inspection.getStatus() == InspectionStatus.FAILED
                || inspection.getStatus() == InspectionStatus.CANCELLED) {
            throw new BusinessException("Results cannot be added to a closed inspection");
        }
        QualityParameter parameter = parameterRepository.findById(request.parameterId())
                .orElseThrow(() -> new ResourceNotFoundException("Quality parameter", request.parameterId()));
        if (!parameter.getProduct().getId().equals(inspection.getProduct().getId())) {
            throw new BusinessException("Quality parameter does not belong to the inspected product");
        }
        List<InspectionResult> existing = resultRepository.findByInspectionId(inspectionId);
        InspectionResult result = existing.stream()
                .filter(r -> r.getParameter().getId().equals(request.parameterId()))
                .findFirst().orElseGet(InspectionResult::new);
        result.setInspection(inspection);
        result.setParameter(parameter);
        result.setMeasuredValue(request.measuredValue());
        result.setPassed(parameter.isWithinTolerance(request.measuredValue()));
        result.setNotes(request.notes());
        resultRepository.save(result);
        if (inspection.getStatus() == InspectionStatus.SCHEDULED) {
            inspection.setStatus(InspectionStatus.IN_PROGRESS);
            inspection.setInspectedAt(Instant.now());
            inspectionRepository.save(inspection);
        }
        auditService.record("INSPECTION_RESULT", "Inspection", String.valueOf(inspectionId),
                "Recorded result for parameter " + parameter.getName() + ": " + request.measuredValue());
        return QualityDtos.InspectionResponse.from(inspection, resultRepository.findByInspectionId(inspectionId));
    }

    @Override
    @Transactional
    public QualityDtos.InspectionResponse complete(Long inspectionId, QualityDtos.CompleteInspectionRequest request) {
        Inspection inspection = findInspection(inspectionId);
        if (inspection.getStatus() == InspectionStatus.PASSED || inspection.getStatus() == InspectionStatus.FAILED
                || inspection.getStatus() == InspectionStatus.CANCELLED) {
            throw new BusinessException("Inspection is already closed");
        }
        long failedResults = resultRepository.countByInspectionIdAndPassedFalse(inspectionId);
        BigDecimal rejected = request.rejectedQuantity() == null ? BigDecimal.ZERO : request.rejectedQuantity();
        boolean failed = failedResults > 0 || rejected.signum() > 0;
        inspection.setStatus(failed ? InspectionStatus.FAILED : InspectionStatus.PASSED);
        inspection.setInspectedAt(Instant.now());
        inspection.setRejectedQuantity(rejected);
        if (failed) {
            inspection.setDefectCategory(request.defectCategory() == null
                    ? DefectCategory.OTHER : request.defectCategory());
        }
        if (request.notes() != null) {
            inspection.setNotes(request.notes());
        }
        inspectionRepository.save(inspection);
        if (failed) {
            String message = "Inspection " + inspection.getInspectionNumber() + " failed for "
                    + inspection.getProduct().getName() + " with " + rejected + " rejected units ("
                    + inspection.getDefectCategory() + ").";
            notificationService.notifyRole(RoleName.QUALITY_INSPECTOR, "Quality inspection failed", message,
                    NotificationType.QUALITY_FAILURE, NotificationSeverity.CRITICAL, "/quality");
            notificationService.notifyRole(RoleName.PRODUCTION_MANAGER, "Quality inspection failed", message,
                    NotificationType.QUALITY_FAILURE, NotificationSeverity.CRITICAL, "/quality");
            createAutoCorrectiveAction(inspection);
        }
        auditService.record("INSPECTION_COMPLETE", "Inspection", String.valueOf(inspectionId),
                "Completed inspection " + inspection.getInspectionNumber() + " with status " + inspection.getStatus());
        return QualityDtos.InspectionResponse.from(inspection,
                resultRepository.findByInspectionId(inspectionId));
    }

    @Override
    @Transactional
    public QualityDtos.InspectionResponse cancel(Long inspectionId) {
        Inspection inspection = findInspection(inspectionId);
        if (inspection.getStatus() == InspectionStatus.PASSED || inspection.getStatus() == InspectionStatus.FAILED) {
            throw new BusinessException("Completed inspections cannot be cancelled");
        }
        inspection.setStatus(InspectionStatus.CANCELLED);
        inspectionRepository.save(inspection);
        auditService.record("INSPECTION_CANCEL", "Inspection", String.valueOf(inspectionId),
                "Cancelled inspection " + inspection.getInspectionNumber());
        return QualityDtos.InspectionResponse.from(inspection,
                resultRepository.findByInspectionId(inspectionId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<QualityDtos.CorrectiveActionResponse> correctiveActions(CorrectiveActionStatus status,
                                                                                String search, Pageable pageable) {
        Page<CorrectiveAction> page = correctiveActionRepository.filter(status, search == null ? "" : search.trim(),
                pageable);
        return PageResponse.from(page, QualityDtos.CorrectiveActionResponse::from);
    }

    @Override
    @Transactional
    public QualityDtos.CorrectiveActionResponse createCorrectiveAction(QualityDtos.CorrectiveActionRequest request) {
        Inspection inspection = findInspection(request.inspectionId());
        CorrectiveAction action = new CorrectiveAction();
        action.setInspection(inspection);
        action.setDescription(request.description());
        action.setRootCause(request.rootCause());
        action.setAssignedTo(request.assignedToId() == null ? null
                : employeeRepository.findById(request.assignedToId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.assignedToId())));
        action.setDueDate(request.dueDate());
        action.setStatus(CorrectiveActionStatus.OPEN);
        correctiveActionRepository.save(action);
        auditService.record("CORRECTIVE_ACTION_CREATE", "CorrectiveAction", String.valueOf(action.getId()),
                "Created corrective action for inspection " + inspection.getInspectionNumber());
        return QualityDtos.CorrectiveActionResponse.from(action);
    }

    @Override
    @Transactional
    public QualityDtos.CorrectiveActionResponse updateCorrectiveAction(
            Long id, QualityDtos.CorrectiveActionUpdateRequest request) {
        CorrectiveAction action = correctiveActionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Corrective action", id));
        if (request.rootCause() != null) {
            action.setRootCause(request.rootCause());
        }
        if (request.actionTaken() != null) {
            action.setActionTaken(request.actionTaken());
        }
        if (request.assignedToId() != null) {
            action.setAssignedTo(employeeRepository.findById(request.assignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee", request.assignedToId())));
        }
        if (request.dueDate() != null) {
            action.setDueDate(request.dueDate());
        }
        if (request.status() != null) {
            action.setStatus(request.status());
            if (request.status() == CorrectiveActionStatus.CLOSED
                    || request.status() == CorrectiveActionStatus.VERIFIED) {
                action.setCompletedAt(Instant.now());
            }
        }
        correctiveActionRepository.save(action);
        auditService.record("CORRECTIVE_ACTION_UPDATE", "CorrectiveAction", String.valueOf(id),
                "Updated corrective action status to " + action.getStatus());
        return QualityDtos.CorrectiveActionResponse.from(action);
    }

    private void createAutoCorrectiveAction(Inspection inspection) {
        if (!correctiveActionRepository.findByInspectionId(inspection.getId()).isEmpty()) {
            return;
        }
        CorrectiveAction action = new CorrectiveAction();
        action.setInspection(inspection);
        action.setDescription("Investigate failed inspection " + inspection.getInspectionNumber()
                + " (" + inspection.getDefectCategory() + ")");
        action.setAssignedTo(inspection.getInspector());
        action.setDueDate(LocalDate.now().plusDays(7));
        action.setStatus(CorrectiveActionStatus.OPEN);
        correctiveActionRepository.save(action);
    }

    private void apply(QualityParameter parameter, QualityDtos.ParameterRequest request) {
        parameter.setProduct(productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", request.productId())));
        parameter.setName(request.name().trim());
        parameter.setUnit(request.unit());
        parameter.setMinValue(request.minValue());
        parameter.setMaxValue(request.maxValue());
        parameter.setTargetValue(request.targetValue());
        parameter.setMethod(request.method());
        parameter.setActive(request.active() == null || request.active());
    }

    private void validateParameterRange(BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new BusinessException("Minimum value cannot be greater than maximum value");
        }
    }

    private Inspection findInspection(Long id) {
        return inspectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inspection", id));
    }

    private String generateNumber() {
        return "INSP-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
