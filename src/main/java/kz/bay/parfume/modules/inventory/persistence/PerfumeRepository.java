package kz.bay.parfume.modules.inventory.persistence;

import jakarta.persistence.LockModeType;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PerfumeRepository extends JpaRepository<Perfume, Long> {
    @Query("select new kz.bay.parfume.modules.inventory.domain.InventoryLabel(p.id,p.brand,p.name,p.sku) from Perfume p where p.id in :ids")
    List<kz.bay.parfume.modules.inventory.domain.InventoryLabel> findLabelsByIdIn(@Param("ids") List<Long> ids);


    Optional<Perfume> findBySku(String sku);

    Optional<Perfume> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    List<Perfume> findAllByOrderByBrandAscNameAsc();

    @Query("select p from Perfume p where p.status = kz.bay.parfume.modules.inventory.domain.PerfumeStatus.ACTIVE and p.stockQuantity <= p.minStockQuantity order by p.stockQuantity asc, p.brand asc, p.name asc")
    List<Perfume> findLowStockActivePerfumes();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Perfume p where p.id = :id")
    Optional<Perfume> findByIdForUpdate(@Param("id") Long id);
}
