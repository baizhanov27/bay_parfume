package kz.bay.parfume.modules.inventory.persistence;

import jakarta.persistence.LockModeType;
import kz.bay.parfume.modules.inventory.domain.Bottle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BottleRepository extends JpaRepository<Bottle, Long> {
    @Query("select new kz.bay.parfume.modules.inventory.domain.InventoryLabel(p.id,'Флакончик',p.name,p.sku) from Bottle p where p.id in :ids")
    List<kz.bay.parfume.modules.inventory.domain.InventoryLabel> findLabelsByIdIn(@Param("ids") List<Long> ids);


    Optional<Bottle> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    List<Bottle> findAllByOrderByNameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bottle b where b.id = :id")
    Optional<Bottle> findByIdForUpdate(@Param("id") Long id);
}
