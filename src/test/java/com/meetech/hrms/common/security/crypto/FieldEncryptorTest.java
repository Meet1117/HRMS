package com.meetech.hrms.common.security.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;

import org.junit.jupiter.api.Test;

class FieldEncryptorTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String OTHER_KEY = Base64.getEncoder().encodeToString("ffffffffffffffffffffffffffffffff".getBytes());

    private final FieldEncryptor encryptor = new FieldEncryptor(KEY);

    @Test
    void shouldRoundTrip_andNeverStoreThePlainValue() {
        String stored = encryptor.encrypt("ABCDE1234F");

        assertThat(stored).startsWith("v1:").doesNotContain("ABCDE1234F");
        assertThat(encryptor.decrypt(stored)).isEqualTo("ABCDE1234F");
    }

    @Test
    void shouldUseAFreshIv_soTheSameValueEncryptsDifferently() {
        assertThat(encryptor.encrypt("123412341234")).isNotEqualTo(encryptor.encrypt("123412341234"));
    }

    @Test
    void shouldDetectTampering() {
        String stored = encryptor.encrypt("000123454321");
        byte[] bytes = Base64.getDecoder().decode(stored.substring(3));
        bytes[bytes.length - 1] ^= 1;
        String tampered = "v1:" + Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> encryptor.decrypt(tampered)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldFailToDecrypt_withADifferentKey() {
        String stored = encryptor.encrypt("ABCDE1234F");

        assertThatThrownBy(() -> new FieldEncryptor(OTHER_KEY).decrypt(stored)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldGiveAStableKeyedHash_forDuplicateChecks() {
        assertThat(encryptor.blindIndex("ABCDE1234F")).isEqualTo(encryptor.blindIndex("ABCDE1234F")).hasSize(64);
        assertThat(encryptor.blindIndex("ABCDE1234F")).isNotEqualTo(new FieldEncryptor(OTHER_KEY).blindIndex("ABCDE1234F"));
    }

    @Test
    void shouldKeepNullsAsNulls() {
        assertThat(encryptor.encrypt(null)).isNull();
        assertThat(encryptor.decrypt(null)).isNull();
    }

    @Test
    void shouldRefuseAWeakOrMalformedKey() {
        assertThatThrownBy(() -> new FieldEncryptor(Base64.getEncoder().encodeToString(new byte[16])))
                .hasMessageContaining("32 bytes");
        assertThatThrownBy(() -> new FieldEncryptor("not base64!")).hasMessageContaining("base64");
    }
}
