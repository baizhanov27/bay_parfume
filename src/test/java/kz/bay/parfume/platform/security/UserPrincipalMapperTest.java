package kz.bay.parfume.platform.security;

import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.security.Role;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class UserPrincipalMapperTest {
    @ParameterizedTest
    @EnumSource(UserStatus.class)
    void preservesAccountAccessRules(UserStatus status) {
        User user = new User();
        user.setId(42L);
        user.setRole(Role.TRADER);
        user.setStatus(status);
        var principal = UserPrincipalMapper.from(user);
        assertThat(principal.id()).isEqualTo(42L);
        assertThat(principal.isEnabled()).isEqualTo(status == UserStatus.ACTIVE);
        assertThat(principal.isAccountNonLocked()).isEqualTo(status != UserStatus.DISABLED);
        assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_TRADER");
    }
}
