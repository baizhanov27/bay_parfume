package kz.bay.parfume.integration.telegram.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kz.bay.parfume.shared.persistence.BaseAuditableEntity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "telegram_accounts")
public class TelegramAccount extends BaseAuditableEntity {

    @Column(nullable = false, unique = true)
    private String chatId;

    private String username;

    private Long linkedUserId;

    @Column(nullable = false)
    private boolean notificationsEnabled = true;
}
