package kz.bay.parfume.repository;

import kz.bay.parfume.entity.audit.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByOrderByCreatedAtDesc();

    boolean existsByActionAndEntityType(String action, String entityType);
}
