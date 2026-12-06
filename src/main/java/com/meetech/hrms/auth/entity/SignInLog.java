package com.meetech.hrms.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import com.meetech.hrms.common.entity.BaseEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.SQLRestriction;

/**
 * One sign-in attempt. {@code createdAt} is when it happened. Append-only; survives the deletion of
 * its account (user id becomes null, the username and name snapshots stay).
 */
@Getter
@Entity
@Table(name = "sign_in_logs")
@SQLRestriction("is_deleted = false")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SignInLog extends BaseEntity {

    static final int USERNAME_MAX = 150;
    static final int USER_AGENT_MAX = 255;
    static final int IP_MAX = 45;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", nullable = false, length = USERNAME_MAX)
    private String username;

    @Column(name = "display_name", length = 100)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 20)
    private SignInOutcome outcome;

    @Column(name = "ip_address", length = IP_MAX)
    private String ipAddress;

    @Column(name = "user_agent", length = USER_AGENT_MAX)
    private String userAgent;

    /**
     * @param user     the account, or null when the username/email matched none
     * @param typed    what was typed – stored only when no account matched
     */
    public SignInLog(User user, String typed, SignInOutcome outcome, String ipAddress, String userAgent) {
        this.userId = user == null ? null : user.getId();
        String name = user != null ? user.getUsername() : (typed == null || typed.isBlank() ? "?" : typed.trim());
        this.username = cut(name, USERNAME_MAX);
        this.displayName = user == null ? null : user.getDisplayName();
        this.outcome = outcome;
        this.ipAddress = cut(ipAddress, IP_MAX);
        this.userAgent = cut(userAgent, USER_AGENT_MAX);
    }

    private static String cut(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
