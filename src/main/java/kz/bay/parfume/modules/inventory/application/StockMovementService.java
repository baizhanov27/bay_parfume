package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.modules.inventory.dto.StockMovementResponse;
import kz.bay.parfume.modules.inventory.domain.StockMovement;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.inventory.persistence.StockMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StockMovementService {

    private final StockMovementRepository stockMovementRepository;

    @Transactional
    public StockMovementResponse record(Long perfumeId, Integer delta, String reason, String sourceType, Long sourceId, Long actorUserId) {
        return record(perfumeId, delta == null ? null : java.math.BigDecimal.valueOf(delta), reason, sourceType, sourceId, actorUserId);
    }

    @Transactional
    public StockMovementResponse record(Long perfumeId, java.math.BigDecimal delta, String reason, String sourceType, Long sourceId, Long actorUserId) {
        if (perfumeId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Не указан парфюм для движения склада");
        }
        if (delta == null || delta.signum() == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Изменение остатка не может быть нулевым");
        }

        StockMovement movement = new StockMovement();
        movement.setPerfumeId(perfumeId);
        movement.setDelta(delta);
        movement.setReason(normalize(reason, "Корректировка остатка", 240));
        movement.setSourceType(normalize(sourceType, "SYSTEM", 80));
        movement.setSourceId(sourceId);
        movement.setCreatedByUserId(actorUserId);

        return toResponse(stockMovementRepository.save(movement));
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> findByPerfumeId(Long perfumeId) {
        return stockMovementRepository.findAllByPerfumeIdOrderByCreatedAtDesc(perfumeId).stream()
                .map(this::toResponse)
                .toList();
    }

    public record HistoryPage(List<StockMovementResponse> items,long total,int page,int size) {}
    @Transactional(readOnly=true)
    public HistoryPage history(Long id,int page,int size) {
        if(page<0||page>100000||size<1||size>100)throw new ApiException(HttpStatus.BAD_REQUEST,"Недопустимая страница");
        var result=stockMovementRepository.findAllByPerfumeIdOrderByCreatedAtDesc(id,org.springframework.data.domain.PageRequest.of(page,size));
        return new HistoryPage(result.getContent().stream().map(this::toResponse).toList(),result.getTotalElements(),page,size);
    }
    private String normalize(String value, String fallback, int maxLength) {
        String normalized = value == null || value.isBlank() ? fallback : value.trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength);
    }

    private StockMovementResponse toResponse(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getPerfumeId(),
                movement.getDelta(),
                movement.getReason(),
                movement.getSourceType(),
                movement.getSourceId(),
                movement.getCreatedByUserId(),
                movement.getCreatedAt()
        );
    }
}
