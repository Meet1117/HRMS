package com.meetech.hrms.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed application settings under the {@code hrms.*} prefix.
 *
 * @param baseUrl   public URL of the app, used for links in emails (no trailing slash)
 * @param mail      outgoing email settings
 * @param bootstrap     first-admin settings (only used while the users table is empty)
 * @param encryptionKey base64 of a 32-byte AES-256 key for sensitive fields (bank, PAN, Aadhaar,
 *                      passport). Losing it means losing that data – keep a secure backup.
 */
@Validated
@ConfigurationProperties(prefix = "hrms")
public record HrmsProperties(
        @NotBlank String baseUrl,
        @NotNull @Valid Mail mail,
        @NotNull Bootstrap bootstrap,
        @NotBlank String encryptionKey) {

    /** @param from sender address for all system emails */
    public record Mail(@NotBlank @Email String from) {
    }

    /**
     * Creates the first Super Admin when no user exists yet. The password must meet the password
     * policy and must be changed at first login. Both values come from env vars, never from Git.
     *
     * @param adminEmail           e.g. it-admin@company.in (blank = don't bootstrap)
     * @param adminInitialPassword temporary password
     */
    public record Bootstrap(String adminEmail, String adminInitialPassword) {

        public boolean isConfigured() {
            return adminEmail != null && !adminEmail.isBlank()
                    && adminInitialPassword != null && !adminInitialPassword.isBlank();
        }
    }

    /** Never print the encryption key or bootstrap password. */
    @Override
    public String toString() {
        return "HrmsProperties[baseUrl=" + baseUrl + "]";
    }

    public String url(String path) {
        return baseUrl.replaceAll("/+$", "") + path;
    }
}
