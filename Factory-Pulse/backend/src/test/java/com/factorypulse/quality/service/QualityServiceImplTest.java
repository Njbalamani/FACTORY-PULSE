package com.factorypulse.quality.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.common.enums.DefectCategory;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.InspectionType;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.BusinessException;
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
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualityServiceImplTest {

    @Mock private QualityParameterRepository parameterRepository;
    @Mock private InspectionRepository inspectionRepository;
    @Mock private InspectionResultRepository resultRepository;
    @Mock private CorrectiveActionRepository correctiveActionRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WorkOrderRepository workOrderRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    @InjectMocks private QualityServiceImpl service;

    private Product product;
    private QualityParameter parameter;
    private Inspection inspection;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(10L);
        product.setName("Widget X100");

        parameter = new QualityParameter();
        parameter.setId(5L);
        parameter.setProduct(product);
        parameter.setName("Length");
        parameter.setUnit("mm");
        parameter.setMinValue(new BigDecimal("99"));
        parameter.setMaxValue(new BigDecimal("101"));

        inspection = new Inspection();
        inspection.setId(7L);
        inspection.setInspectionNumber("INS-0001");
        inspection.setProduct(product);
        inspection.setType(InspectionType.IN_PROCESS);
        inspection.setScheduledDate(LocalDate.now());
        inspection.setSampleSize(10);
        inspection.setStatus(InspectionStatus.SCHEDULED);
    }

    private QualityDtos.ParameterRequest parameterRequest(BigDecimal min, BigDecimal max) {
        return new QualityDtos.ParameterRequest(10L, "Length", "mm", min, max, new BigDecimal("100"),
                "Caliper", true);
    }

    @Test
    void createParameterRejectsDuplicateName() {
        when(parameterRepository.existsByProductIdAndNameIgnoreCase(10L, "Length")).thenReturn(true);

        assertThatThrownBy(() -> service.createParameter(parameterRequest(new BigDecimal("99"),
                new BigDecimal("101"))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
        verify(parameterRepository, never()).save(any());
    }

    @Test
    void createParameterRejectsMinimumAboveMaximum() {
        when(parameterRepository.existsByProductIdAndNameIgnoreCase(10L, "Length")).thenReturn(false);

        assertThatThrownBy(() -> service.createParameter(parameterRequest(new BigDecimal("101"),
                new BigDecimal("99"))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Minimum value");
        verify(parameterRepository, never()).save(any());
    }

    @Test
    void createParameterPersistsParameter() {
        when(parameterRepository.existsByProductIdAndNameIgnoreCase(10L, "Length")).thenReturn(false);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));

        QualityDtos.ParameterResponse response = service.createParameter(
                parameterRequest(new BigDecimal("99"), new BigDecimal("101")));

        assertThat(response.name()).isEqualTo("Length");
        assertThat(response.productId()).isEqualTo(10L);
        assertThat(response.active()).isTrue();
        verify(parameterRepository).save(any(QualityParameter.class));
    }

    @Test
    void scheduleRejectsNonPositiveSampleSize() {
        QualityDtos.InspectionRequest request = new QualityDtos.InspectionRequest(null, 10L, null,
                InspectionType.FINAL, LocalDate.now(), 0, null);

        assertThatThrownBy(() -> service.schedule(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Sample size");
        verify(inspectionRepository, never()).save(any());
    }

    @Test
    void scheduleRequiresEitherProductOrWorkOrder() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());
        QualityDtos.InspectionRequest request = new QualityDtos.InspectionRequest(null, 999L, null,
                InspectionType.FINAL, LocalDate.now(), 5, null);

        assertThatThrownBy(() -> service.schedule(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("product or work order");
    }

    @Test
    void recordResultRejectsClosedInspection() {
        inspection.setStatus(InspectionStatus.PASSED);
        when(inspectionRepository.findById(7L)).thenReturn(Optional.of(inspection));

        assertThatThrownBy(() -> service.recordResult(7L,
                new QualityDtos.RecordResultRequest(5L, new BigDecimal("100"), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("closed inspection");
    }

    @Test
    void recordResultRejectsParameterFromAnotherProduct() {
        Product otherProduct = new Product();
        otherProduct.setId(11L);
        parameter.setProduct(otherProduct);
        when(inspectionRepository.findById(7L)).thenReturn(Optional.of(inspection));
        when(parameterRepository.findById(5L)).thenReturn(Optional.of(parameter));

        assertThatThrownBy(() -> service.recordResult(7L,
                new QualityDtos.RecordResultRequest(5L, new BigDecimal("100"), null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("does not belong");
    }

    @Test
    void recordResultComputesPassAndStartsInspection() {
        when(inspectionRepository.findById(7L)).thenReturn(Optional.of(inspection));
        when(parameterRepository.findById(5L)).thenReturn(Optional.of(parameter));
        when(resultRepository.findByInspectionId(7L)).thenReturn(List.of());

        QualityDtos.InspectionResponse response = service.recordResult(7L,
                new QualityDtos.RecordResultRequest(5L, new BigDecimal("100.5"), "within spec"));

        assertThat(inspection.getStatus()).isEqualTo(InspectionStatus.IN_PROGRESS);
        assertThat(inspection.getInspectedAt()).isNotNull();
        assertThat(response.status()).isEqualTo(InspectionStatus.IN_PROGRESS);

        ArgumentCaptor<InspectionResult> captor = ArgumentCaptor.forClass(InspectionResult.class);
        verify(resultRepository).save(captor.capture());
        assertThat(captor.getValue().isPassed()).isTrue();
        assertThat(captor.getValue().getMeasuredValue()).isEqualByComparingTo("100.5");
    }

    @Test
    void completeMarksInspectionPassedWhenNoFailures() {
        inspection.setStatus(InspectionStatus.IN_PROGRESS);
        when(inspectionRepository.findById(7L)).thenReturn(Optional.of(inspection));
        when(resultRepository.countByInspectionIdAndPassedFalse(7L)).thenReturn(0L);
        when(resultRepository.findByInspectionId(7L)).thenReturn(List.of());

        QualityDtos.InspectionResponse response = service.complete(7L,
                new QualityDtos.CompleteInspectionRequest(BigDecimal.ZERO, null, null));

        assertThat(response.status()).isEqualTo(InspectionStatus.PASSED);
        assertThat(inspection.getInspectedAt()).isNotNull();
        verify(notificationService, never()).notifyRole(any(), anyString(), anyString(), any(), any(), anyString());
        verify(correctiveActionRepository, never()).save(any());
    }

    @Test
    void completeMarksInspectionFailedAndCreatesCorrectiveAction() {
        inspection.setStatus(InspectionStatus.IN_PROGRESS);
        when(inspectionRepository.findById(7L)).thenReturn(Optional.of(inspection));
        when(resultRepository.countByInspectionIdAndPassedFalse(7L)).thenReturn(1L);
        when(resultRepository.findByInspectionId(7L)).thenReturn(List.of());
        when(correctiveActionRepository.findByInspectionId(7L)).thenReturn(List.of());

        QualityDtos.InspectionResponse response = service.complete(7L,
                new QualityDtos.CompleteInspectionRequest(new BigDecimal("2"), DefectCategory.DIMENSIONAL, null));

        assertThat(response.status()).isEqualTo(InspectionStatus.FAILED);
        assertThat(response.rejectedQuantity()).isEqualByComparingTo("2");
        assertThat(response.defectCategory()).isEqualTo(DefectCategory.DIMENSIONAL);
        verify(notificationService).notifyRole(eq(RoleName.QUALITY_INSPECTOR), anyString(), anyString(),
                eq(NotificationType.QUALITY_FAILURE), eq(NotificationSeverity.CRITICAL), eq("/quality"));
        verify(notificationService).notifyRole(eq(RoleName.PRODUCTION_MANAGER), anyString(), anyString(),
                eq(NotificationType.QUALITY_FAILURE), eq(NotificationSeverity.CRITICAL), eq("/quality"));
        verify(correctiveActionRepository).save(any(CorrectiveAction.class));
    }

    @Test
    void updateCorrectiveActionSetsCompletionTimeWhenClosed() {
        CorrectiveAction action = new CorrectiveAction();
        action.setId(3L);
        action.setInspection(inspection);
        action.setDescription("Recalibrate tooling");
        action.setStatus(CorrectiveActionStatus.OPEN);
        when(correctiveActionRepository.findById(3L)).thenReturn(Optional.of(action));

        QualityDtos.CorrectiveActionResponse response = service.updateCorrectiveAction(3L,
                new QualityDtos.CorrectiveActionUpdateRequest("worn tool", "replaced", null, null,
                        CorrectiveActionStatus.CLOSED));

        assertThat(response.status()).isEqualTo(CorrectiveActionStatus.CLOSED);
        assertThat(action.getCompletedAt()).isNotNull();
        assertThat(action.getActionTaken()).isEqualTo("replaced");
        verify(correctiveActionRepository).save(action);
    }
}
