package kz.bay.parfume.modules.sales.persistence;

import kz.bay.parfume.modules.sales.domain.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    List<Sale> findAllByOrderByCreatedAtDesc();

    List<Sale> findAllByTraderIdOrderByCreatedAtDesc(Long traderId);

    List<Sale> findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(OffsetDateTime start, OffsetDateTime end);

    List<Sale> findAllByShiftId(Long shiftId);

    Optional<Sale> findByTraderIdAndIdempotencyKey(Long traderId, String idempotencyKey);
}
