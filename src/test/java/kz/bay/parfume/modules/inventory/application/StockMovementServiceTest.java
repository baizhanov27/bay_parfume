package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.modules.inventory.dto.StockMovementResponse;
import kz.bay.parfume.modules.inventory.domain.StockMovement;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.inventory.persistence.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockMovementServiceTest {

    @Mock
    private StockMovementRepository stockMovementRepository;

    @InjectMocks
    private StockMovementService stockMovementService;

    @Test
    void record_createsMovementAndNormalizesBlankFields() {
        when(stockMovementRepository.save(any(StockMovement.class))).thenAnswer(invocation -> {
            StockMovement movement = invocation.getArgument(0);
            movement.setId(11L);
            return movement;
        });

        StockMovementResponse response = stockMovementService.record(3L, 5, "  ", null, 99L, 7L);

        assertThat(response.id()).isEqualTo(11L);
        assertThat(response.perfumeId()).isEqualTo(3L);
        assertThat(response.delta()).isEqualByComparingTo("5");
        assertThat(response.reason()).isEqualTo("Корректировка остатка");
        assertThat(response.sourceType()).isEqualTo("SYSTEM");
        assertThat(response.sourceId()).isEqualTo(99L);
        assertThat(response.createdByUserId()).isEqualTo(7L);
    }

    @Test
    void record_rejectsZeroDelta() {
        assertThatThrownBy(() -> stockMovementService.record(3L, 0, "x", "TEST", null, null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Изменение остатка не может быть нулевым");

        verify(stockMovementRepository, never()).save(any());
    }

    @Test
    void findByPerfumeId_returnsMovementsInRepositoryOrder() {
        StockMovement movement = new StockMovement();
        movement.setId(1L);
        movement.setPerfumeId(3L);
        movement.setDelta(-2);
        movement.setReason("Продажа");
        movement.setSourceType("SALE");
        movement.setSourceId(10L);
        movement.setCreatedByUserId(8L);
        when(stockMovementRepository.findAllByPerfumeIdOrderByCreatedAtDesc(3L)).thenReturn(List.of(movement));

        List<StockMovementResponse> responses = stockMovementService.findByPerfumeId(3L);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().sourceType()).isEqualTo("SALE");
        assertThat(responses.getFirst().delta()).isEqualByComparingTo("-2");
    }
}
