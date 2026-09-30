package kz.bay.parfume.integration.telegram.application;

import kz.bay.parfume.integration.telegram.config.TelegramProperties;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.Role;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiConsumer;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.*;

class TelegramBotServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    @SuppressWarnings("unchecked")
    private final BiConsumer<String, String> delivery = mock(BiConsumer.class);

    private TelegramBotService bot(String configuredChats) {
        TelegramBotService bot = mock(TelegramBotService.class, CALLS_REAL_METHODS);
        ReflectionTestUtils.setField(bot, "properties", new TelegramProperties(null, configuredChats, null,
                false, null, false, false, 1000, 20));
        ReflectionTestUtils.setField(bot, "userRepository", users);
        doAnswer(call -> { delivery.accept(call.getArgument(0), call.getArgument(1)); return null; })
                .when(bot).notifyUser(anyString(), anyString());
        return bot;
    }

    private User user(String chat, Role role, UserStatus status) {
        User user = new User();
        user.setTelegramChatId(chat);
        user.setRole(role);
        user.setStatus(status);
        return user;
    }

    @Test
    void sendsToAllActiveAdminsWithoutConfigurationAndDeduplicatesChats() {
        when(users.findAllByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)).thenReturn(List.of(
                user("101", Role.ADMIN, UserStatus.ACTIVE),
                user("202", Role.ADMIN, UserStatus.ACTIVE),
                user("101", Role.ADMIN, UserStatus.ACTIVE),
                user(null, Role.ADMIN, UserStatus.ACTIVE),
                user(" ", Role.ADMIN, UserStatus.ACTIVE)));

        bot("").notifyAdmins("Касса открыта");

        verify(delivery).accept("101", "Касса открыта");
        verify(delivery).accept("202", "Касса открыта");
        verifyNoMoreInteractions(delivery);
    }

    @Test
    void keepsUnlinkedLegacyRecipientsButDoesNotBypassRoleOrStatus() {
        when(users.findAllByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE))
                .thenReturn(List.of(user("101", Role.ADMIN, UserStatus.ACTIVE)));
        when(users.findAllByTelegramChatId("202"))
                .thenReturn(List.of(user("202", Role.TRADER, UserStatus.ACTIVE)));
        when(users.findAllByTelegramChatId("303"))
                .thenReturn(List.of(user("303", Role.ADMIN, UserStatus.DISABLED)));
        when(users.findAllByTelegramChatId("404"))
                .thenReturn(List.of(user("404", Role.ADMIN, UserStatus.PENDING_PASSWORD)));

        bot(" 101,202,303,404,505,505, ,").notifyAdmins("message");

        verify(delivery).accept("101", "message");
        verify(delivery).accept("505", "message");
        verifyNoMoreInteractions(delivery);
    }

    @Test
    void resolvesRecipientsAgainAfterActivationPromotionDemotionAndDisable() {
        User admin = user("101", Role.ADMIN, UserStatus.PENDING_PASSWORD);
        User trader = user("202", Role.TRADER, UserStatus.ACTIVE);
        List<User> accounts = List.of(admin, trader);
        when(users.findAllByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)).thenAnswer(call ->
                accounts.stream().filter(u -> u.getRole() == Role.ADMIN
                        && u.getStatus() == UserStatus.ACTIVE).toList());
        TelegramBotService bot = bot(null);

        bot.notifyAdmins("pending");
        verifyNoInteractions(delivery);
        admin.setStatus(UserStatus.ACTIVE);
        bot.notifyAdmins("registered");
        trader.setRole(Role.ADMIN);
        bot.notifyAdmins("promoted");
        trader.setRole(Role.TRADER);
        bot.notifyAdmins("demoted");
        admin.setStatus(UserStatus.DISABLED);
        bot.notifyAdmins("disabled");

        verify(delivery).accept("101", "registered");
        verify(delivery).accept("101", "promoted");
        verify(delivery).accept("202", "promoted");
        verify(delivery).accept("101", "demoted");
        verifyNoMoreInteractions(delivery);
    }
}
