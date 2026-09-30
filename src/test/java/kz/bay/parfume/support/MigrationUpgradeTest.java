package kz.bay.parfume.support;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import javax.sql.DataSource;
import java.sql.*;
import liquibase.Liquibase;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.changelog.*;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.parser.ChangeLogParserFactory;
import liquibase.resource.ClassLoaderResourceAccessor;
import static org.assertj.core.api.Assertions.*;

class MigrationUpgradeTest extends PostgresIntegrationTest {
    @Autowired DataSource dataSource;
    private static final String MASTER="db/changelog/db.changelog-master.yaml";

    @Test void pre011UpgradeRanksNightShiftsInBusinessTimezone() throws Exception {
        try(var connection=dataSource.getConnection(); var resources=new ClassLoaderResourceAccessor()) {
            var database=isolatedDatabase(connection);
            legacyThrough010(database,resources);
            try(var sql=connection.createStatement()) {
                sql.execute("SET TIME ZONE 'UTC'");
                sql.execute("insert into users(id,full_name,email,role,status,created_at,updated_at) values (1,'Test','test@test.local','ADMIN','ACTIVE',now(),now())");
                sql.execute("insert into cash_shifts(opened_by_user_id,status,opening_cash,opened_at,closing_cash,closed_at,closed_by_user_id) values (1,'CLOSED',0,'2026-09-24T20:00:00Z',0,'2026-09-24T21:00:00Z',1),(1,'CLOSED',0,'2026-09-25T01:00:00Z',0,'2026-09-25T02:00:00Z',1)");
            }
            new Liquibase(MASTER,resources,database).update(new Contexts(),new LabelExpression());
            try(var sql=connection.createStatement(); var rows=sql.executeQuery("select daily_shift_number from cash_shifts order by opened_at")) {
                assertThat(rows.next()).isTrue(); assertThat(rows.getInt(1)).isEqualTo(1);
                assertThat(rows.next()).isTrue(); assertThat(rows.getInt(1)).isEqualTo(2);
            }
        }
    }

    @Test void multipleOpenUpgradeHaltsThenInstallsGuardAfterReconciliation() throws Exception {
        try(var connection=dataSource.getConnection(); var resources=new ClassLoaderResourceAccessor()) {
            var database=isolatedDatabase(connection);
            legacyThrough010(database,resources);
            try(var sql=connection.createStatement()) {
                sql.execute("insert into users(id,full_name,email,role,status,created_at,updated_at) values (1,'Test','a@test.local','ADMIN','ACTIVE',now(),now()),(2,'Test','b@test.local','ADMIN','ACTIVE',now(),now())");
                sql.execute("insert into cash_shifts(opened_by_user_id,status,opening_cash,opened_at) values (1,'OPEN',0,'2026-09-25T01:00:00Z'),(2,'OPEN',0,'2026-09-25T02:00:00Z')");
            }
            assertThatThrownBy(() -> new Liquibase(MASTER,resources,database).update(new Contexts(),new LabelExpression()))
                    .hasStackTraceContaining("Multiple OPEN cash shifts");
            try(var sql=connection.createStatement();var rows=sql.executeQuery("select count(*) from cash_shifts where status='OPEN'")) {
                rows.next(); assertThat(rows.getInt(1)).isEqualTo(2);
            }
            try(var sql=connection.createStatement()) {
                sql.execute("update cash_shifts set status='CLOSED',closing_cash=0,closed_at=opened_at + interval '1 hour',closed_by_user_id=opened_by_user_id where opened_by_user_id=2");
            }
            new Liquibase(MASTER,resources,database).update(new Contexts(),new LabelExpression());
            try(var sql=connection.createStatement()) {
                assertThatThrownBy(() -> sql.execute("insert into cash_shifts(opened_by_user_id,status,opening_cash,opened_at,business_date,daily_shift_number) values (2,'OPEN',0,'2026-09-26T01:00:00Z','2026-09-26',1)"))
                        .isInstanceOf(SQLException.class).hasMessageContaining("uk_one_open_cash_shift_global");
            }
        }
    }

    private liquibase.database.Database isolatedDatabase(Connection connection) throws Exception {
        String schema="upgrade_"+java.util.UUID.randomUUID().toString().replace("-","");
        try(var sql=connection.createStatement()) { sql.execute("CREATE SCHEMA "+schema); }
        connection.setSchema(schema);
        var database=DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(connection));
        database.setDefaultSchemaName(schema); database.setLiquibaseSchemaName(schema);
        return database;
    }
    private void legacyThrough010(liquibase.database.Database database,ClassLoaderResourceAccessor resources) throws Exception {
        var parsed=ChangeLogParserFactory.getInstance().getParser(MASTER,resources).parse(MASTER,new ChangeLogParameters(database),resources);
        var legacy=new DatabaseChangeLog(MASTER);
        for(var change:parsed.getChangeSets()) {
            legacy.addChangeSet(change);
            if(change.getId().equals("010-production-shift-and-price-hardening")) break;
        }
        new Liquibase(legacy,resources,database).update(new Contexts(),new LabelExpression());
    }
}
