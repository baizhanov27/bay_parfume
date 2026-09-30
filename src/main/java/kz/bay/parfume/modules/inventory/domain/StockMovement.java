package kz.bay.parfume.modules.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import kz.bay.parfume.shared.persistence.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "stock_movements")
public class StockMovement extends BaseEntity {

    @Column(nullable = false)
    private Long perfumeId;

    @Column(nullable = false, precision = 12, scale = 2)
    private java.math.BigDecimal delta;
    public void setDelta(java.math.BigDecimal value) { this.delta = value; }
    public void setDelta(int value) { this.delta = java.math.BigDecimal.valueOf(value); }

    @Column(nullable = false, length = 240)
    private String reason;

    @Column(nullable = false, length = 80)
    private String sourceType;

    private Long sourceId;

    private Long createdByUserId;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
