package com.meetech.hrms.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Sign-in logs showed "0:0:0:0:0:0:0:1" for a sign-in on the server machine – shown as 127.0.0.1 now. */
class ClientIpTest {

    @ParameterizedTest
    @CsvSource({
        "0:0:0:0:0:0:0:1,           127.0.0.1",
        "::1,                       127.0.0.1",
        "[::1],                     127.0.0.1",
        "127.0.0.1,                 127.0.0.1",
        "::ffff:192.168.1.23,       192.168.1.23",
        "0:0:0:0:0:ffff:c0a8:117,   192.168.1.23",
        "192.168.1.23,              192.168.1.23",
        "' 10.0.0.7 ',              10.0.0.7",
        "FE80::1%en0,               fe80::1",
        "2401:4900:1C3A::1,         2401:4900:1c3a::1",
    })
    void shouldShowAddressesTheWayPeopleReadThem(String raw, String expected) {
        assertThat(ClientIp.normalize(raw)).isEqualTo(expected);
    }

    @Test
    void shouldNeverResolveHostNames_andKeepUnknownValues() {
        assertThat(ClientIp.normalize("example.com")).isEqualTo("example.com");
        assertThat(ClientIp.normalize("   ")).isNull();
        assertThat(ClientIp.normalize(null)).isNull();
    }
}
