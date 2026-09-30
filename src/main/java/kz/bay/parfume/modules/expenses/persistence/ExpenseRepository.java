package kz.bay.parfume.modules.expenses.persistence;

import kz.bay.parfume.modules.expenses.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByCreatedAtDesc();

    List<Expense> findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(OffsetDateTime start, OffsetDateTime end);

    List<Expense> findAllByCashShiftIdOrderByCreatedAtDesc(Long cashShiftId);
}
