package dev.marcos.apigateway.session;

import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import org.springframework.security.crypto.encrypt.BytesEncryptor;

class EncryptedSessionSerializer implements RedisSerializer<Object> {

    private final RedisSerializer<Object> delegate;
    private final BytesEncryptor encryptor;

    EncryptedSessionSerializer(RedisSerializer<Object> delegate, BytesEncryptor encryptor) {
        this.delegate = delegate;
        this.encryptor = encryptor;
    }

    @Override
    public byte[] serialize(Object value) throws SerializationException {
        return value == null ? new byte[0] : encryptor.encrypt(delegate.serialize(value));
    }

    @Override
    public Object deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        byte[] plain;
        try {
            plain = encryptor.decrypt(bytes);
        } catch (IllegalStateException e) {
            return null;
        }
        return delegate.deserialize(plain);
    }
}