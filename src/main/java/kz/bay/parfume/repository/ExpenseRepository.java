package kz.bay.parfume.repository;

import kz.bay.parfume.entity.expense.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByCreatedAtDesc();

    List<Expense> findAllByCreatedAtBetweenOrderByCreatedAtDesc(OffsetDateTime start, OffsetDateTime end);

    List<Expense> findAllByCashShiftIdOrderByCreatedAtDesc(Long cashShiftId);
}
