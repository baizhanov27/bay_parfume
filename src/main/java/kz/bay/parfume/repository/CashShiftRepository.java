package kz.bay.parfume.repository;

import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.enums.CashShiftStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface CashShiftRepository extends JpaRepository<CashShift, Long> {

    Optional<CashShift> findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(Long openedByUserId, CashShiftStatus status);

    Optional<CashShift> findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus status);

    boolean existsByOpenedByUserIdAndStatus(Long openedByUserId, CashShiftStatus status);

    @Query("""
            select coalesce(max(c.dailyShiftNumber), 0)
            from CashShift c
            where c.openedAt >= :dayStart and c.openedAt < :dayEnd
            """)
    int findMaxDailyShiftNumber(
            @Param("dayStart") OffsetDateTime dayStart,
            @Param("dayEnd") OffsetDateTime dayEnd
    );
}
