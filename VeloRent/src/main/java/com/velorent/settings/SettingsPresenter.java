package com.velorent.settings;

import com.velorent.auth.AuthService;
import com.velorent.auth.AuthenticatedUser;

import java.sql.SQLException;
import java.util.List;

/** Settings operations, keeping database work out of the JavaFX view. */
public final class SettingsPresenter {
    public boolean updateProfile(AuthenticatedUser user, String name, String username) throws SQLException {
        return AuthService.updateProfile(user, name, username);
    }
    public boolean changePassword(AuthenticatedUser user, String current, String next) throws SQLException {
        return AuthService.changePassword(user, current, next);
    }
    public List<AuthService.SupportThread> supportThreads() throws SQLException { return AuthService.supportThreads(); }
    public List<AuthService.SupportMessage> supportMessages(int userId) throws SQLException { return AuthService.supportMessages(userId); }
    public void addSupportMessage(int userId, String sender, String message) throws SQLException {
        AuthService.addSupportMessage(userId, sender, message);
    }
}
