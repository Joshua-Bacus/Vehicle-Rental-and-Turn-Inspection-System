package com.velorent.auth;

import java.sql.SQLException;

/** Coordinates authentication screens with the authentication service. */
public final class AuthPresenter {
    public AuthenticatedUser login(String login, String password) throws SQLException {
        return AuthService.login(login, password);
    }

    public void register(String name, String email, String username, String address, String password) throws SQLException {
        AuthService.register(name, email, username, address, password);
    }
}
