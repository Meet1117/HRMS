package com.meetech.hrms.common.security.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

/**
 * Use on sensitive String columns: {@code @Convert(converter = EncryptedStringConverter.class)}.
 * Encrypts on save, decrypts on load. Spring creates it (Hibernate uses Spring's bean container),
 * so the key comes from configuration.
 */
@Component
@Converter
@RequiredArgsConstructor
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    private final FieldEncryptor fieldEncryptor;

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return fieldEncryptor.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return fieldEncryptor.decrypt(dbData);
    }
}
