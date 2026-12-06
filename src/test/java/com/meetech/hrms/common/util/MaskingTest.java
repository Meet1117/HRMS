package com.meetech.hrms.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MaskingTest {

    @Test
    void shouldMaskLikeTheDesignSystem() {
        assertThat(Masking.pan("ABCDE1234F")).isEqualTo("XXXXX1234F");
        assertThat(Masking.aadhaar("234512341234")).isEqualTo("XXXX-XXXX-1234");
        assertThat(Masking.bankAccount("000123454321")).isEqualTo("XXXXXXXX4321");
        assertThat(Masking.keepLast("A1234567", 3)).isEqualTo("XXXXX567");
    }

    @Test
    void shouldNotRevealTheLengthOfBankAccounts() {
        assertThat(Masking.bankAccount("123456789")).hasSameSizeAs(Masking.bankAccount("123456789012345678"));
    }

    @Test
    void shouldKeepNullsAsNulls() {
        assertThat(Masking.pan(null)).isNull();
        assertThat(Masking.aadhaar(null)).isNull();
        assertThat(Masking.bankAccount(null)).isNull();
    }
}
