package com.example.bookingmovietickets;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public class SharedPrefManager {

    private static final String PREF_NAME = "UserSession";

    private static final String KEY_USER_ID = "USER_ID";
    private static final String KEY_AVATAR_URL = "AVATAR_URL";
    private static final String KEY_FULL_NAME = "FULL_NAME";
    private static final String KEY_EMAIL = "EMAIL";
    private static final String KEY_PHONE = "PHONE";
    private static final String KEY_GENDER = "GENDER";
    private static final String KEY_DOB = "DOB";
    private static final String KEY_ROLE = "ROLE";
    private static final String KEY_JWT_TOKEN = "JWT_TOKEN";
    private static final String KEY_PENDING_VOUCHER = "PENDING_VOUCHER_CODE";
    private static final String KEY_SHOWTIME_REMINDER = "SHOWTIME_REMINDER_ENABLED";
    private static final String KEY_PENDING_SUCCESS_NOTIFS = "PENDING_SUCCESS_NOTIFS";
    private static final String KEY_SENT_SUCCESS_IDS = "SENT_SUCCESS_IDS";
    private static final String KEY_SENT_REMINDER_IDS = "SENT_REMINDER_IDS";
    private static final String KEY_SENT_VOUCHER_IDS = "SENT_VOUCHER_IDS";
    private static final String KEY_NOTIF_OCCURRED_PREFIX = "NOTIF_OCCURRED_";
    private static final String KEY_DISMISSED_NOTIFS = "DISMISSED_NOTIFS";

    public static final String NOTIF_KEY_SUCCESS = "SUCCESS_";
    public static final String NOTIF_KEY_REMINDER = "REMINDER_";
    public static final String NOTIF_KEY_VOUCHER = "VOUCHER_";

    private static SharedPrefManager instance;
    private final SharedPreferences sharedPreferences;

    private SharedPrefManager(Context context) {
        sharedPreferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized SharedPrefManager getInstance(Context context) {
        if (instance == null) {
            instance = new SharedPrefManager(context);
        }
        return instance;
    }

    public void setShowtimeReminderEnabled(boolean enabled) {
        sharedPreferences.edit().putBoolean(KEY_SHOWTIME_REMINDER, enabled).apply();
    }

    public boolean isShowtimeReminderEnabled() {
        return sharedPreferences.getBoolean(KEY_SHOWTIME_REMINDER, true);
    }

    public Set<String> getDismissedNotifs() {
        return sharedPreferences.getStringSet(KEY_DISMISSED_NOTIFS, new HashSet<>());
    }

    public void dismissNotification(String uniqueKey) {
        Set<String> set = new HashSet<>(sharedPreferences.getStringSet(KEY_DISMISSED_NOTIFS, new HashSet<>()));
        set.add(uniqueKey);
        sharedPreferences.edit().putStringSet(KEY_DISMISSED_NOTIFS, set).apply();
    }

    public long getNotificationOccurred(String key, long defaultValue) {
        return sharedPreferences.getLong(KEY_NOTIF_OCCURRED_PREFIX + key, defaultValue);
    }

    public void markNotificationOccurred(String key, long timestamp) {
        sharedPreferences.edit().putLong(KEY_NOTIF_OCCURRED_PREFIX + key, timestamp).apply();
    }

    public boolean isSuccessPushSent(int bookingId) {
        Set<String> set = sharedPreferences.getStringSet(KEY_SENT_SUCCESS_IDS, new HashSet<>());
        return set.contains(String.valueOf(bookingId));
    }

    public void markSuccessPushSent(int bookingId) {
        Set<String> set = new HashSet<>(sharedPreferences.getStringSet(KEY_SENT_SUCCESS_IDS, new HashSet<>()));
        set.add(String.valueOf(bookingId));
        sharedPreferences.edit().putStringSet(KEY_SENT_SUCCESS_IDS, set).apply();
    }

    public void addPendingSuccessNotif(int bookingId, String movieTitle) {
        Set<String> set = new HashSet<>(sharedPreferences.getStringSet(KEY_PENDING_SUCCESS_NOTIFS, new HashSet<>()));
        set.add(bookingId + ":::" + movieTitle);
        sharedPreferences.edit().putStringSet(KEY_PENDING_SUCCESS_NOTIFS, set).apply();
    }

    public Set<String> getPendingSuccessNotifs() {
        return sharedPreferences.getStringSet(KEY_PENDING_SUCCESS_NOTIFS, new HashSet<>());
    }

    public void clearPendingSuccessNotifs() {
        sharedPreferences.edit().remove(KEY_PENDING_SUCCESS_NOTIFS).apply();
    }

    public boolean isReminderSent(int bookingId) {
        Set<String> set = sharedPreferences.getStringSet(KEY_SENT_REMINDER_IDS, new HashSet<>());
        return set.contains(String.valueOf(bookingId));
    }

    public void markReminderSent(int bookingId) {
        Set<String> set = new HashSet<>(sharedPreferences.getStringSet(KEY_SENT_REMINDER_IDS, new HashSet<>()));
        set.add(String.valueOf(bookingId));
        sharedPreferences.edit().putStringSet(KEY_SENT_REMINDER_IDS, set).apply();
    }

    public boolean isVoucherSent(int promoId) {
        Set<String> set = sharedPreferences.getStringSet(KEY_SENT_VOUCHER_IDS, new HashSet<>());
        return set.contains(String.valueOf(promoId));
    }

    public void markVoucherSent(int promoId) {
        Set<String> set = new HashSet<>(sharedPreferences.getStringSet(KEY_SENT_VOUCHER_IDS, new HashSet<>()));
        set.add(String.valueOf(promoId));
        sharedPreferences.edit().putStringSet(KEY_SENT_VOUCHER_IDS, set).apply();
    }

    public void saveAvatarUrl(String avatarUrl) {
        sharedPreferences.edit().putString(KEY_AVATAR_URL, avatarUrl).apply();
    }

    public String getAvatarUrl() {
        return sharedPreferences.getString(KEY_AVATAR_URL, null);
    }

    public void saveUserId(int userId) {
        sharedPreferences.edit().putInt(KEY_USER_ID, userId).apply();
    }

    public int getUserId() {
        return sharedPreferences.getInt(KEY_USER_ID, -1);
    }

    public void saveFullName(String fullName) {
        sharedPreferences.edit().putString(KEY_FULL_NAME, fullName).apply();
    }

    public String getFullName() {
        return sharedPreferences.getString(KEY_FULL_NAME, "Người dùng");
    }

    public void saveEmail(String email) {
        sharedPreferences.edit().putString(KEY_EMAIL, email).apply();
    }

    public String getEmail() {
        return sharedPreferences.getString(KEY_EMAIL, "");
    }

    public void savePhone(String phone) {
        sharedPreferences.edit().putString(KEY_PHONE, phone).apply();
    }

    public String getPhone() {
        return sharedPreferences.getString(KEY_PHONE, "");
    }

    public void saveGender(String gender) {
        sharedPreferences.edit().putString(KEY_GENDER, gender).apply();
    }

    public String getGender() {
        return sharedPreferences.getString(KEY_GENDER, "Nam");
    }

    public void saveDob(String dob) {
        sharedPreferences.edit().putString(KEY_DOB, dob).apply();
    }

    public String getDob() {
        return sharedPreferences.getString(KEY_DOB, "01/01/2000");
    }

    public void saveRole(String role) {
        sharedPreferences.edit().putString(KEY_ROLE, role).apply();
    }

    public String getRole() {
        return sharedPreferences.getString(KEY_ROLE, "user");
    }

    public void saveJwtToken(String token) {
        sharedPreferences.edit().putString(KEY_JWT_TOKEN, token).apply();
    }

    public String getJwtToken() {
        return sharedPreferences.getString(KEY_JWT_TOKEN, null);
    }

    public void setPendingVoucherCode(String code) {
        sharedPreferences.edit().putString(KEY_PENDING_VOUCHER, code).apply();
    }

    public String getPendingVoucherCode() {
        return sharedPreferences.getString(KEY_PENDING_VOUCHER, "");
    }

    public void clearPendingVoucherCode() {
        sharedPreferences.edit().remove(KEY_PENDING_VOUCHER).apply();
    }

    public void saveUserSession(int userId, String fullName, String email, String phone, String role, String token, String avatarUrl) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(KEY_USER_ID, userId);
        editor.putString(KEY_FULL_NAME, fullName);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_PHONE, phone);
        editor.putString(KEY_ROLE, role);
        editor.putString(KEY_JWT_TOKEN, token);
        if (avatarUrl != null) {
            editor.putString(KEY_AVATAR_URL, avatarUrl);
        }
        editor.apply();
    }

    public void clearSession() {
        sharedPreferences.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_AVATAR_URL)
                .remove(KEY_FULL_NAME)
                .remove(KEY_EMAIL)
                .remove(KEY_PHONE)
                .remove(KEY_GENDER)
                .remove(KEY_DOB)
                .remove(KEY_ROLE)
                .remove(KEY_JWT_TOKEN)
                .remove(KEY_PENDING_VOUCHER)
                .remove(KEY_PENDING_SUCCESS_NOTIFS)
                .apply();
    }

    public boolean isLoggedIn() {
        return getUserId() != -1;
    }
}
