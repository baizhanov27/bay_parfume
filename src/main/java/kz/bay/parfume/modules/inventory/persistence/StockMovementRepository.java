package kz.bay.parfume.modules.inventory.persistence;

import kz.bay.parfume.modules.inventory.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    org.springframework.data.domain.Page<StockMovement> findAllByPerfumeIdOrderByCreatedAtDesc(Long perfumeId, org.springframework.data.domain.Pageable pageable);

    List<StockMovement> findAllByPerfumeIdOrderByCreatedAtDesc(Long perfumeId);
}
