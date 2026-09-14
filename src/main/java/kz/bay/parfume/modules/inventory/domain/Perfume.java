package kz.bay.parfume.modules.inventory.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import kz.bay.parfume.shared.persistence.BaseAuditableEntity;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "perfumes")
public class Perfume extends BaseAuditableEntity {

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer volumeMl;

    @Column(nullable = false, unique = true)
    private String sku;

    @Column(columnDefinition = "TEXT")
    private String imageDataUrl;

    @Column(nullable = false)
    private BigDecimal purchasePrice;

    @Column(nullable = false)
    private BigDecimal salePrice;

    @Column(nullable = false)
    private Integer stockQuantity;

    @Column(nullable = false)
    private Integer minStockQuantity;

    @Column(nullable = false)
    private Integer maxSaleVolumeMl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PerfumeStatus status;
}
