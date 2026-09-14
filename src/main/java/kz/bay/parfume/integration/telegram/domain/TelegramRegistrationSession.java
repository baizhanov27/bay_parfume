package kz.bay.parfume.integration.telegram.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import kz.bay.parfume.shared.persistence.BaseEntity;
import kz.bay.parfume.shared.security.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "telegram_registration_sessions")
public class TelegramRegistrationSession extends BaseEntity {

    @Column(nullable = false, unique = true, length = 64)
    private String chatId;

    @Column(length = 64)
    private String telegramUserId;

    @Column(nullable = false, length = 40)
    private String step;

    private String fullName;

    private String phone;

    @Column(length = 12)
    private String phoneVerificationCode;

    private OffsetDateTime phoneVerificationExpiresAt;

    @Column(nullable = false)
    private int phoneVerificationAttempts;

    private OffsetDateTime phoneVerifiedAt;

    private String email;

    @Enumerated(EnumType.STRING)
    private Role requestedRole;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}
