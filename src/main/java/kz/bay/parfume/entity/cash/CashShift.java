package kz.bay.parfume.entity.cash;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import kz.bay.parfume.common.entity.BaseEntity;
import kz.bay.parfume.enums.CashShiftStatus;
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
