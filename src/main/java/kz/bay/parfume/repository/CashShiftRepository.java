package kz.bay.parfume.repository;

import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.enums.CashShiftStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CashShiftRepository extends JpaRepository<CashShift, Long> {

    Optional<CashShift> findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus status);

    boolean existsByStatus(CashShiftStatus status);
}
