package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.modules.inventory.domain.Bottle;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.modules.inventory.dto.BottleUpdateRequest;
import kz.bay.parfume.modules.inventory.persistence.BottleRepository;
import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

class BottleServiceTest {
    @Test
    void metadataAndPhotoAndStatusChangesPreserveSoldStock() {
        BottleRepository repository = mock(BottleRepository.class);
        var service = new BottleService(repository, mock(AuditLogService.class), mock(NotificationGateway.class));
        Bottle bottle = new Bottle();
        bottle.setId(1L);
        bottle.setStockQuantity(80);
        bottle.setMinStockQuantity(2);
        bottle.setSalePrice(new BigDecimal("30"));
        bottle.setStatus(PerfumeStatus.ACTIVE);
        when(repository.findByIdForUpdate(1L)).thenReturn(Optional.of(bottle));
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        var request = new BottleUpdateRequest("Bottle", 10, "B1", BigDecimal.TEN, new BigDecimal("30"), 2, null);
        assertThat(service.update(1L, request).stockQuantity()).isEqualTo(80);
        assertThat(service.updateImage(1L, null).stockQuantity()).isEqualTo(80);
        assertThat(bottle.getSalePrice()).isEqualByComparingTo("30");
        assertThat(service.archive(1L).stockQuantity()).isEqualTo(80);
        assertThat(service.restore(1L).stockQuantity()).isEqualTo(80);
        verify(repository, never()).findById(any());
    }
}
