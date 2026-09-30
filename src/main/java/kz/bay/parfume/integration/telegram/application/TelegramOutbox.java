package kz.bay.parfume.integration.telegram.application;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
@Service
@RequiredArgsConstructor
public class TelegramOutbox {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final TelegramPayloadCipher cipher;
    @Transactional
    public void enqueue(Map<String,Object> message) {
        try { jdbc.update("insert into notification_outbox(payload) values (?)",cipher.encrypt(mapper.writeValueAsString(message))); }
        catch(com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalStateException("Cannot serialize notification"); }
    }
}
