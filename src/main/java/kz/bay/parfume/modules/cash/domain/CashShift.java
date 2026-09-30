package kz.bay.parfume.modules.cash.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import kz.bay.parfume.shared.persistence.BaseEntity;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "cash_shifts")
public class CashShift extends BaseEntity {

    @Column(nullable = false)
    private Long openedByUserId;

    @Column(nullable = false)
    private Integer dailyShiftNumber;

    @Column(nullable = false)
    private java.time.LocalDate businessDate;

    private Long closedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CashShiftStatus status;

    @Column(nullable = false)
    private BigDecimal openingCash;

    private BigDecimal closingCash;

    @Column(nullable = false)
    private OffsetDateTime openedAt;

    private OffsetDateTime closedAt;
}
