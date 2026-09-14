package kz.bay.parfume.modules.audit.persistence;

import kz.bay.parfume.modules.audit.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findAllByOrderByCreatedAtDesc();

    boolean existsByActionAndEntityType(String action, String entityType);
}
