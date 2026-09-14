package kz.bay.parfume.modules.inventory.persistence;

import kz.bay.parfume.modules.inventory.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findAllByPerfumeIdOrderByCreatedAtDesc(Long perfumeId);
}
