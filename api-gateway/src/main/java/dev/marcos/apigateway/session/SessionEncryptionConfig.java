package dev.marcos.apigateway.session;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.session.MapSession;
import org.springframework.session.config.SessionRepositoryCustomizer;
import org.springframework.session.data.redis.RedisSessionMapper;
import org.springframework.session.data.redis.RedisSessionRepository;
import org.springframework.util.Assert;
import java.time.Instant;

@Configuration
public class SessionEncryptionConfig {

    private static final String SALT = "6c65616972ee696e67";

    @Bean
    RedisSerializer<Object> springSessionDefaultRedisSerializer(
            @Value("${leairning.session.encryption-key}") String key
    ) {
        Assert.isTrue(key.length() >= 32, "SESSION_ENCRYPTION_KEY must have at least 32 characters");
        return new EncryptedSessionSerializer(RedisSerializer.java(), Encryptors.stronger(key, SALT));
    }

    @Bean
    SessionRepositoryCustomizer<RedisSessionRepository> discardUnreadableSessions() {
        var mapper = new RedisSessionMapper();
        return repository -> repository.setRedisSessionMapper((id, entries) -> {
            try {
                return mapper.apply(id, entries);
            } catch (IllegalStateException e) {
                var expired = new MapSession(id);
                expired.setLastAccessedTime(Instant.EPOCH);
                return expired;
            }
        });
    }
}