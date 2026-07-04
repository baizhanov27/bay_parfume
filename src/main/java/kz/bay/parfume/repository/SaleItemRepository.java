package kz.bay.parfume.repository;

import kz.bay.parfume.entity.sale.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    List<SaleItem> findAllBySaleId(Long saleId);

    List<SaleItem> findAllBySaleIdIn(Collection<Long> saleIds);
}
