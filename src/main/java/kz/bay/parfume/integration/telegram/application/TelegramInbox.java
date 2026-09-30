package kz.bay.parfume.integration.telegram.application;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
@Service
@lombok.extern.slf4j.Slf4j
public class TelegramInbox {
    private final JdbcTemplate jdbc; private final TelegramUpdateRouter router; private final TransactionTemplate tx;
    private final ObjectMapper mapper; private final TelegramPayloadCipher cipher;
    public TelegramInbox(JdbcTemplate jdbc,TelegramUpdateRouter router,PlatformTransactionManager manager,ObjectMapper mapper,TelegramPayloadCipher cipher) {
        this.jdbc=jdbc;this.router=router;this.tx=new TransactionTemplate(manager);this.mapper=mapper;this.cipher=cipher;
    }
    public Long nextOffset() { return jdbc.queryForObject("select next_offset from telegram_poll_cursor where id=1",Long.class); }
    public void accept(TelegramUpdate update) { accept(update,false); }
    public void accept(TelegramUpdate update, boolean polling) {
        if(update==null || update.updateId()==null || update.updateId()<0 || update.updateId()==Long.MAX_VALUE) throw new ApiException(HttpStatus.BAD_REQUEST,"Telegram update_id обязателен");
        try {
            tx.executeWithoutResult(status -> {
                String chat=update.message()!=null && update.message().chat()!=null ? String.valueOf(update.message().chat().id()) : "unknown";
                jdbc.queryForList("select pg_advisory_xact_lock(4342106,hashtext(?))",chat);
                boolean dead=Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from telegram_inbox_failures where update_id=? and status='DEAD')",Boolean.class,update.updateId()));
                int inserted=jdbc.update("insert into telegram_inbox(update_id) values (?) on conflict do nothing",update.updateId());
                if(inserted==1 && !dead) router.handle(update);
                if(!dead) jdbc.update("delete from telegram_inbox_failures where update_id=?",update.updateId());
                if(polling) advance(update.updateId());
            });
        } catch(RuntimeException failure) {
            boolean dead=Boolean.TRUE.equals(tx.execute(status -> {
                String payload;
                try {payload=cipher.encrypt(mapper.writeValueAsString(update));} catch(Exception e) {throw new IllegalStateException("Cannot store failed update");}
                Integer attempts=jdbc.queryForObject("insert into telegram_inbox_failures(update_id,payload,error_type) values (?,?,?) on conflict(update_id) do update set attempts=telegram_inbox_failures.attempts+1,error_type=excluded.error_type,updated_at=now() returning attempts",Integer.class,update.updateId(),payload,failure.getClass().getSimpleName());
                if(attempts>=5) {
                    jdbc.update("update telegram_inbox_failures set status='DEAD' where update_id=?",update.updateId());
                    if(polling) advance(update.updateId());
                    log.error("Telegram update quarantined updateId={} errorType={}",update.updateId(),failure.getClass().getSimpleName());
                    return true;
                }
                return false;
            }));
            if(!dead) throw failure;
        }
    }
    private void advance(long id) { jdbc.update("update telegram_poll_cursor set next_offset=greatest(coalesce(next_offset,0),?) where id=1",id+1); }
}
