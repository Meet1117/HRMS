package com.meetech.hrms.common.web;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;

/**
 * The client's IP address as people expect to read it (sign-in logs, log lines).
 *
 * <p>It is the address the connection comes from. Behind the production Nginx that is the visitor's
 * own address, because {@code server.forward-headers-strategy: native} (application-prod.yml) takes it
 * from the X-Forwarded-For header Nginx sets. Opened on the server machine itself (http://localhost),
 * it is the loopback address – shown as 127.0.0.1 instead of Java's "0:0:0:0:0:0:0:1".
 */
public final class ClientIp {

    public static final String LOOPBACK = "127.0.0.1";

    /** Only IP literals are parsed – never a host name, so this never triggers a DNS lookup. */
    private static final Pattern IP_LITERAL = Pattern.compile("^[0-9a-fA-F:.]+$");

    private ClientIp() {
    }

    public static String of(HttpServletRequest request) {
        return normalize(request.getRemoteAddr());
    }

    /**
     * "0:0:0:0:0:0:0:1" / "::1" → 127.0.0.1; "::ffff:192.168.1.5" → 192.168.1.5; "[fe80::1%en0]" →
     * fe80::1; anything else is returned trimmed (lower-case for IPv6).
     */
    static String normalize(String address) {
        if (address == null || address.isBlank()) {
            return null;
        }
        String value = address.trim();
        if (value.startsWith("[") && value.endsWith("]")) {
            value = value.substring(1, value.length() - 1);
        }
        int zone = value.indexOf('%');
        if (zone >= 0) {
            value = value.substring(0, zone);
        }
        if (!IP_LITERAL.matcher(value).matches()) {
            return value;
        }
        try {
            InetAddress ip = InetAddress.getByName(value);       // a literal: parsed, not looked up
            if (ip.isLoopbackAddress()) {
                return LOOPBACK;
            }
            return value.contains(":") && ip.getAddress().length == 4
                    ? ip.getHostAddress()                         // IPv4 sent in IPv6 form
                    : value.toLowerCase(Locale.ROOT);
        } catch (UnknownHostException ex) {
            return value;                                         // not a valid literal – keep it as it came
        }
    }
}
