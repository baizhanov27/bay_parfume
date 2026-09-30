package kz.bay.parfume.integration.telegram.application;
import kz.bay.parfume.integration.telegram.config.TelegramProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.util.Map;
@Component
public class TelegramTransport {
    private final TelegramProperties properties;
    private final RestClient client;
    public TelegramTransport(TelegramProperties properties, RestClient.Builder builder) {
        this.properties=properties;
        var factory=new SimpleClientHttpRequestFactory();factory.setConnectTimeout(3000);factory.setReadTimeout(5000);
        client=builder.clone().requestFactory(factory).build();
    }
    public void send(Map<String,Object> body) {
        if(properties.botToken()==null || properties.botToken().isBlank()) throw new IllegalStateException("Telegram unavailable");
        var result=client.post().uri("https://api.telegram.org/bot{token}/sendMessage",properties.botToken()).body(body).retrieve().body(Map.class);
        if(result==null || !Boolean.TRUE.equals(result.get("ok"))) throw new IllegalStateException("Telegram delivery rejected");
    }
}
