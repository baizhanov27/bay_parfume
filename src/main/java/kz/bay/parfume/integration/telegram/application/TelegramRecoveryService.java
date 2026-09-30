package kz.bay.parfume.integration.telegram.application;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import kz.bay.parfume.shared.security.*;
import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Service
@lombok.RequiredArgsConstructor
public class TelegramRecoveryService {
    private final JdbcTemplate jdbc;
    private final TelegramInbox inbox;
    private final TelegramPayloadCipher cipher;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper;
    private void admin(){if(SecurityUtils.requireCurrentUser().role()!=Role.ADMIN)throw new ApiException(HttpStatus.FORBIDDEN,"Доступно только ADMIN");}
    public Map<String,Object> failures(){admin();return Map.of("notifications",jdbc.queryForList("select id,status,attempts,created_at,last_error from notification_outbox where status='DEAD' order by id limit 100"),"updates",jdbc.queryForList("select update_id,status,attempts,error_type,updated_at from telegram_inbox_failures where status='DEAD' order by update_id limit 100"));}
    @Transactional public void retryNotification(long id){admin();if(jdbc.update("update notification_outbox set status='PENDING',attempts=0,available_at=now(),last_error=null where id=? and status='DEAD' and payload is not null",id)!=1)throw new ApiException(HttpStatus.CONFLICT,"Сообщение не находится в DEAD");}
    // Replay is atomic with inbox effects; a failed replay leaves the original quarantine intact.
    @Transactional public void replayUpdate(long id){
        admin();var rows=jdbc.queryForList("select payload from telegram_inbox_failures where update_id=? and status='DEAD' for update",id);
        if(rows.isEmpty())throw new ApiException(HttpStatus.CONFLICT,"Update не находится в DEAD");
        kz.bay.parfume.integration.telegram.dto.TelegramUpdate update;
        try{update=mapper.readValue(cipher.decrypt((String)rows.getFirst().get("payload")),kz.bay.parfume.integration.telegram.dto.TelegramUpdate.class);}catch(Exception e){throw new IllegalStateException("Cannot decode quarantined update");}
        jdbc.update("delete from telegram_inbox_failures where update_id=?",id);jdbc.update("delete from telegram_inbox where update_id=?",id);
        inbox.accept(update);
    }
}
