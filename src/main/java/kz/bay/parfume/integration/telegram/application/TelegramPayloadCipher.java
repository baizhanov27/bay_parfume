package kz.bay.parfume.integration.telegram.application;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
@Component
public class TelegramPayloadCipher {
    private final SecretKeySpec key;
    public TelegramPayloadCipher(@Value("${app.notification-encryption-key:${app.jwt.secret}}") String secret) {
        if(secret==null || secret.trim().length()<32) throw new IllegalStateException("Notification encryption key must contain at least 32 characters");
        try { key = new SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(("notification-outbox:"+secret).getBytes(StandardCharsets.UTF_8)),"AES"); }
        catch(Exception e) { throw new IllegalStateException("Cannot initialize outbox encryption"); }
    }
    public String encrypt(String text) {
        try {
            byte[] iv=new byte[12];new SecureRandom().nextBytes(iv);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));
            return Base64.getEncoder().encodeToString(iv)+":"+Base64.getEncoder().encodeToString(cipher.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch(Exception e) { throw new IllegalStateException("Cannot encrypt outbox payload"); }
    }
    public String decrypt(String text) {
        try {
            String[] parts=text.split(":",2);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.getDecoder().decode(parts[0])));
            return new String(cipher.doFinal(Base64.getDecoder().decode(parts[1])),StandardCharsets.UTF_8);
        } catch(Exception e) { throw new IllegalStateException("Cannot decrypt outbox payload"); }
    }
}
