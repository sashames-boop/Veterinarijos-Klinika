package lt.veterinarija.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import lt.veterinarija.app.model.ApiModels.User;
import lt.veterinarija.app.network.SessionStore;

//issaugoma paskyra ir sesija
public final class SessionManager implements SessionStore {
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();
    private int generation;

    public SessionManager(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences("user_session", Context.MODE_PRIVATE);
    }
    public synchronized void saveUser(User user) {
        if (user == null || user.id <= 0) throw new IllegalArgumentException("Invalid server response.");
        preferences.edit().putString("user", gson.toJson(user)).apply();
    }
    public synchronized User getCurrentUser() {
        try {
            User user = gson.fromJson(preferences.getString("user", ""), User.class);
            return user != null && user.id > 0 ? user : null;
        } catch (RuntimeException e) { clearSession(); return null; }
    }
    @Override public synchronized String getCookie() { return preferences.getString("cookie", ""); }
    @Override public synchronized String getBaseUrl() { return preferences.getString("base_url", "http://10.0.2.2:8080/api"); }
    @Override public synchronized int generation() { return generation; }
    @Override public synchronized void saveCookie(String cookie, int requestGeneration) {
        if (generation == requestGeneration) preferences.edit().putString("cookie", cookie).apply();
    }
    @Override public synchronized void clearSession() {
        generation++;
        preferences.edit().remove("user").remove("cookie").apply();
    }
    public synchronized void setBaseUrl(String value) {
        String normalized = lt.veterinarija.app.network.ApiClient.normalizeBaseUrl(value);
        clearSession();
        preferences.edit().putString("base_url", normalized).apply();
    }
}
