package kz.bay.parfume.bootstrap;

import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class InitialAdminSeederTest {
    @Test
    void productionWithoutAdminAndCredentialsFailsBeforeWriting() {
        UserRepository users = mock(UserRepository.class);
        var seeder = new InitialAdminSeeder(users, null);
        ReflectionTestUtils.setField(seeder, "productionMode", true);
        assertThatThrownBy(seeder::run).isInstanceOf(IllegalStateException.class);
        verify(users, never()).save(any());
    }

    @Test
    void existingAdminDoesNotRequireKeepingBootstrapPassword() {
        UserRepository users = mock(UserRepository.class);
        when(users.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)).thenReturn(1L);
        var seeder = new InitialAdminSeeder(users, null);
        ReflectionTestUtils.setField(seeder, "productionMode", true);
        assertThatCode(seeder::run).doesNotThrowAnyException();
        verify(users, never()).save(any());
    }
}
