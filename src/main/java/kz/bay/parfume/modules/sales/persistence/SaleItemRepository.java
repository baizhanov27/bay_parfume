package kz.bay.parfume.modules.sales.persistence;

import kz.bay.parfume.modules.sales.domain.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    List<SaleItem> findAllBySaleId(Long saleId);

    List<SaleItem> findAllBySaleIdIn(Collection<Long> saleIds);
}
