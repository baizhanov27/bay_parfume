package kz.bay.parfume.modules.sales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import kz.bay.parfume.shared.persistence.BaseEntity;
import kz.bay.parfume.modules.sales.domain.SaleItemType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "sale_items")
public class SaleItem extends BaseEntity {

    @Column(nullable = false)
    private Long saleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SaleItemType itemType;

    @Column
    private Long perfumeId;

    @Column
    private Long bottleId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 16, scale = 4)
    private BigDecimal purchasePriceAtSale;

    @Column(precision = 12, scale = 2)
    private BigDecimal oilMl;

    @Column(precision = 12, scale = 2)
    private BigDecimal waterMl;
}
