package kz.bay.parfume.repository;

import jakarta.persistence.LockModeType;
import kz.bay.parfume.entity.perfume.Perfume;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PerfumeRepository extends JpaRepository<Perfume, Long> {

    Optional<Perfume> findBySku(String sku);

    Optional<Perfume> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    List<Perfume> findAllByOrderByBrandAscNameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Perfume p where p.id = :id")
    Optional<Perfume> findByIdForUpdate(@Param("id") Long id);
}
