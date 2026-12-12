package com.velorent.shared;

import com.velorent.auth.AuthenticatedUser;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Local per-account in-app alert preferences. */
public final class NotificationPreferences {
    private static final Preferences PREFS=Preferences.userRoot().node("com/velorent/notifications");
    private NotificationPreferences(){}
    private static String key(AuthenticatedUser user,String setting){return "user."+user.id()+"."+setting;}
    public static boolean enabled(AuthenticatedUser user){return PREFS.getBoolean(key(user,"enabled"),true);}
    public static boolean rentalUpdates(AuthenticatedUser user){return PREFS.getBoolean(key(user,"rentals"),true);}
    public static boolean vehicleIssues(AuthenticatedUser user){return PREFS.getBoolean(key(user,"issues"),true);}
    public static boolean sound(AuthenticatedUser user){return user.isPrivileged()&&PREFS.getBoolean(key(user,"sound"),true);}
    public static void save(AuthenticatedUser user,boolean enabled,boolean rentals,boolean issues,boolean sound){
        PREFS.putBoolean(key(user,"enabled"),enabled);PREFS.putBoolean(key(user,"rentals"),rentals);PREFS.putBoolean(key(user,"issues"),issues);
        PREFS.putBoolean(key(user,"sound"),user.isPrivileged()&&sound);
        try{PREFS.flush();}catch(BackingStoreException ignored){}
    }
}