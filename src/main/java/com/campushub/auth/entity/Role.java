package com.campushub.auth.entity;

/**
 * Application roles supported by CampusHub.
 */
public enum Role {
    STUDENT,
    FACULTY,
    MODERATOR,
    ADMIN;

    /**
     * Returns the Spring Security authority name for the role.
     *
     * @return role authority value
     */
    public String getAuthority() {
        return "ROLE_" + name();
    }
}
