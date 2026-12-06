package com.meetech.hrms.common.security;

/**
 * How much data a scoped permission covers, from narrowest to widest. When a user's roles grant
 * the same permission with different scopes, the widest one applies.
 */
public enum DataScope {
    /** Own records only. */
    SELF,
    /** Own + the reporting tree (direct and indirect reports). */
    TEAM,
    /** Everyone in the user's department. */
    DEPARTMENT,
    /** Everyone in the user's branch. */
    BRANCH,
    /** The whole company. */
    ALL;

    public static DataScope widest(DataScope a, DataScope b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}
