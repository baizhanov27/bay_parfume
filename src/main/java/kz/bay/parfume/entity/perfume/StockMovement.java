package kz.bay.parfume.entity.perfume;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import kz.bay.parfume.common.entity.BaseEntity;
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

    @Column(nullable = false)
    private Integer delta;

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
