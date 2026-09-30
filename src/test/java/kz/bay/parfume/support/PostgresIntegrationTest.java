package kz.bay.parfume.support;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.transaction.annotation.*;
import org.springframework.test.context.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import kz.bay.parfume.shared.security.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@org.junit.jupiter.api.condition.EnabledIf("kz.bay.parfume.support.PostgresTestDatabase#available")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public abstract class PostgresIntegrationTest {
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry) { PostgresTestDatabase.configure(registry); }
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PlatformTransactionManager manager;
    protected Long user(String role) {
        return jdbc.queryForObject("insert into users(full_name,email,role,status,created_at,updated_at) values ('Test',?,?,'ACTIVE',now(),now()) returning id",
                Long.class, java.util.UUID.randomUUID()+"@test.local", role);
    }
    protected void actor(Long id) {
        var user = new AuthenticatedUser(id,"Test","test@test.local","hash",Role.ADMIN,true,true);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user,"",user.getAuthorities()));
    }
    @org.junit.jupiter.api.AfterEach void clearActor() { SecurityContextHolder.clearContext(); }
}
