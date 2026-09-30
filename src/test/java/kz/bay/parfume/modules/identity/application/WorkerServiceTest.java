package kz.bay.parfume.modules.identity.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.identity.dto.UserRoleUpdateRequest;
import kz.bay.parfume.modules.identity.dto.UserStatusUpdateRequest;
import kz.bay.parfume.modules.identity.dto.WorkerResponse;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkerServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private AuditLogService auditLogService;

    @Mock
    private kz.bay.parfume.modules.identity.persistence.PasswordSetupTokenRepository passwordSetupTokenRepository;
    @Mock
    private kz.bay.parfume.modules.identity.persistence.RefreshTokenRepository refreshTokenRepository;

    @Mock
    private kz.bay.parfume.modules.identity.persistence.AdminInvariantLock adminInvariantLock;

    @InjectMocks
    private WorkerService workerService;

    @Test
    void enablingUserWithoutPasswordPreservesPasswordSetup() {
        for (UserStatus previous : new UserStatus[]{UserStatus.DISABLED, UserStatus.PENDING_PASSWORD}) {
            User trader = user(5L, Role.TRADER, previous);
            when(userRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(trader));
            when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
            WorkerResponse response = workerService.updateStatus(5L, new UserStatusUpdateRequest(UserStatus.ACTIVE, null));
            assertThat(response.status()).isEqualTo(UserStatus.PENDING_PASSWORD);
        }
        verifyNoInteractions(passwordSetupTokenRepository, refreshTokenRepository);
    }

    @Test
    void enablingUserWithPasswordRestoresActiveStatus() {
        User trader = user(5L, Role.TRADER, UserStatus.DISABLED);
        trader.setPasswordHash("existing-password-hash");
        when(userRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(trader));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertThat(workerService.updateStatus(5L, new UserStatusUpdateRequest(UserStatus.ACTIVE, null)).status())
                .isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void updateStatus_disablesUserNotifiesUserAndWritesAuditLog() {
        User trader = user(5L, Role.TRADER, UserStatus.ACTIVE);
        trader.setTelegramChatId("100500");
        when(userRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(trader));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            WorkerResponse response = workerService.updateStatus(5L, new UserStatusUpdateRequest(UserStatus.DISABLED, "уволен"));

            assertThat(response.status()).isEqualTo(UserStatus.DISABLED);
            verify(passwordSetupTokenRepository).deleteAllByUserId(5L);
            verify(refreshTokenRepository).deleteAllByUserId(5L);
            verify(notifications).notifyUser("100500", "Ваш доступ отключён. Причина: уволен");
            verify(auditLogService).log(1L, "USER_STATUS_UPDATED", "USER", 5L,
                    "status=ACTIVE->DISABLED; reason=уволен");
        }
    }

    @Test
    void updateStatus_rejectsSelfDisable() {
        User admin = user(1L, Role.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(admin));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            assertThatThrownBy(() -> workerService.updateStatus(1L, new UserStatusUpdateRequest(UserStatus.DISABLED, "ошибка")))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Нельзя отключить свой аккаунт");

            verify(userRepository, never()).save(any());
            verifyNoInteractions(notifications, auditLogService);
        }
    }

    @Test
    void updateStatus_rejectsLastActiveAdminDisable() {
        User admin = user(2L, Role.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(admin));
        when(userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)).thenReturn(1L);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            assertThatThrownBy(() -> workerService.updateStatus(2L, new UserStatusUpdateRequest(UserStatus.DISABLED, "нет")))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Нельзя отключить последнего активного администратора");

            var order = org.mockito.Mockito.inOrder(adminInvariantLock, userRepository);
            order.verify(adminInvariantLock).acquire();
            order.verify(userRepository).findByIdForUpdate(2L);
            order.verify(userRepository).countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE);
            verify(userRepository, never()).save(any());
        }
    }

    @Test
    void updateRole_changesTraderToAdminAndWritesAuditLog() {
        User trader = user(5L, Role.TRADER, UserStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(trader));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            WorkerResponse response = workerService.updateRole(5L, new UserRoleUpdateRequest(Role.ADMIN));

            assertThat(response.role()).isEqualTo(Role.ADMIN);
            verify(auditLogService).log(1L, "USER_ROLE_UPDATED", "USER", 5L, "role=TRADER->ADMIN");
        }
    }

    @Test
    void updateRole_rejectsLastActiveAdminDowngrade() {
        User admin = user(2L, Role.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(admin));
        when(userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)).thenReturn(1L);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            assertThatThrownBy(() -> workerService.updateRole(2L, new UserRoleUpdateRequest(Role.TRADER)))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Нельзя изменить роль последнего активного администратора");

            var order = org.mockito.Mockito.inOrder(adminInvariantLock, userRepository);
            order.verify(adminInvariantLock).acquire();
            order.verify(userRepository).findByIdForUpdate(2L);
            order.verify(userRepository).countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE);
            verify(userRepository, never()).save(any());
        }
    }

    private User user(Long id, Role role, UserStatus status) {
        User user = new User();
        user.setId(id);
        user.setFullName(role.name() + " User");
        user.setPhone("+996700000000");
        user.setEmail("user" + id + "@bay.kz");
        user.setRole(role);
        user.setStatus(status);
        return user;
    }
}
