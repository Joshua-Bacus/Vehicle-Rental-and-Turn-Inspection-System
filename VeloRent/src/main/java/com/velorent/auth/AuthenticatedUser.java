package com.velorent.auth;

public record AuthenticatedUser(int id, String name, String username, String role) {
    public boolean isPrivileged() { return "admin".equals(role) || "inspector".equals(role); }
}
