package kz.bay.parfume.integration.telegram.application;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.Map;
@Component
@lombok.extern.slf4j.Slf4j
public class TelegramOutboxWorker {
    private final JdbcTemplate jdbc; private final ObjectMapper mapper; private final TelegramPayloadCipher cipher;
    private final TelegramTransport transport; private final TransactionTemplate tx;
    public TelegramOutboxWorker(JdbcTemplate jdbc,ObjectMapper mapper,TelegramPayloadCipher cipher,TelegramTransport transport,PlatformTransactionManager manager) {
        this.jdbc=jdbc;this.mapper=mapper;this.cipher=cipher;this.transport=transport;tx=new TransactionTemplate(manager);
    }
    @org.springframework.beans.factory.annotation.Value("${app.telegram.outbox-enabled:true}") private boolean enabled;
    @Scheduled(fixedDelayString="${app.telegram.outbox-interval-ms:2000}")
    public void tick() { if(enabled) deliver(); }
    public void deliver() {
        jdbc.update("update notification_outbox set status='DEAD',last_error='LeaseExpired' where status='SENDING' and attempts>=8 and available_at<=now()");
        for(int i=0;i<20;i++) {
            var job=tx.execute(status -> {
                var rows=jdbc.queryForList("select id,payload,attempts from notification_outbox where status in ('PENDING','SENDING') and available_at<=now() order by id for update skip locked limit 1");
                if(rows.isEmpty()) return null;
                var row=rows.getFirst();
                jdbc.update("update notification_outbox set status='SENDING',attempts=attempts+1,available_at=now()+interval '60 seconds' where id=?",row.get("id"));
                return row;
            });
            if(job==null) return;
            long id=((Number)job.get("id")).longValue();int attempt=((Number)job.get("attempts")).intValue()+1;
            try {
                transport.send(mapper.readValue(cipher.decrypt((String)job.get("payload")),new TypeReference<Map<String,Object>>(){}));
                jdbc.update("update notification_outbox set status='DELIVERED',payload=null,last_error=null where id=? and status='SENDING' and attempts=?",id,attempt);
            } catch(Exception e) {
                String error=e.getClass().getSimpleName();
                jdbc.update("update notification_outbox set status=?,last_error=?,available_at=now()+(? * interval '1 second') where id=? and status='SENDING' and attempts=?",
                        attempt>=8?"DEAD":"PENDING",error,Math.min(3600,5*(1<<Math.min(attempt,9))),id,attempt);
                log.warn("Telegram delivery failed notificationId={} attempt={} errorType={}",id,attempt,error);
            }
        }
    }
}
