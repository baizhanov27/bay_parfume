package kz.bay.parfume.support;

import java.sql.DriverManager;
import java.util.UUID;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

/** Every Spring test context gets its own schema; never loads application .env credentials. */
public final class PostgresTestDatabase {
    private static PostgreSQLContainer<?> container;
    private PostgresTestDatabase() {}
    public static boolean available() {
        boolean available=System.getProperty("test.database.url") != null || DockerClientFactory.instance().isDockerAvailable();
        if(!available && Boolean.getBoolean("test.database.required")) throw new IllegalStateException("Release requires PostgreSQL: provide test.database.url or Docker");
        return available;
    }
    public static synchronized void configure(DynamicPropertyRegistry registry) {
        String url = System.getProperty("test.database.url");
        String user = System.getProperty("test.database.user", "postgres");
        String password = System.getProperty("test.database.password", "");
        if (url == null) {
            if (container == null) {
                container = new PostgreSQLContainer<>("postgres:16-alpine");
                container.start();
            }
            url = container.getJdbcUrl(); user = container.getUsername(); password = container.getPassword();
        }
        String schema = "baytest_" + UUID.randomUUID().toString().replace("-", "");
        try (var connection = DriverManager.getConnection(url, user, password); var statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
        } catch (Exception e) { throw new IllegalStateException("Cannot create isolated test schema", e); }
        String scopedUrl = url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema;
        String username = user, secret = password;
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "5");
        registry.add("spring.datasource.hikari.minimum-idle", () -> "0");
        registry.add("spring.datasource.url", () -> scopedUrl);
        registry.add("spring.datasource.username", () -> username);
        registry.add("spring.datasource.password", () -> secret);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.liquibase.enabled", () -> "true");
        registry.add("spring.liquibase.default-schema", () -> schema);
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> schema);
    }
}
