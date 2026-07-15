package kz.bay.parfume.repository;

import kz.bay.parfume.entity.perfume.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findAllByPerfumeIdOrderByCreatedAtDesc(Long perfumeId);
}
