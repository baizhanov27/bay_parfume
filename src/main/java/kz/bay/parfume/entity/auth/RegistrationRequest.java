package kz.bay.parfume.entity.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import kz.bay.parfume.common.entity.BaseAuditableEntity;
import kz.bay.parfume.enums.RegistrationStatus;
import kz.bay.parfume.enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "registration_requests")
public class RegistrationRequest extends BaseAuditableEntity {

    @Column(nullable = false)
    private String fullName;

    private String phone;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role requestedRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationStatus status;

    @Column(nullable = false)
    private String telegramChatId;

    private String telegramUserId;

    private String adminComment;

    private OffsetDateTime processedAt;

    private Long processedByUserId;
}
