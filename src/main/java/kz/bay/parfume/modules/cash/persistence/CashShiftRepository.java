package kz.bay.parfume.modules.cash.persistence;

import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface CashShiftRepository extends JpaRepository<CashShift, Long> {

    Optional<CashShift> findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(Long openedByUserId, CashShiftStatus status);

    Optional<CashShift> findFirstByOpenedByUserIdOrderByOpenedAtDesc(Long openedByUserId);

    Optional<CashShift> findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus status);

    Optional<CashShift> findFirstByOrderByOpenedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CashShift c where c.id = :id")
    Optional<CashShift> findByIdForUpdate(@Param("id") Long id);

    boolean existsByStatus(CashShiftStatus status);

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
