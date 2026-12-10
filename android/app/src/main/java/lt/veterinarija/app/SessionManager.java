package lt.veterinarija.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import lt.veterinarija.app.model.ApiModels.User;
import lt.veterinarija.app.network.SessionStore;
import lt.veterinarija.app.network.ApiClient;

//issaugoma paskyra ir sesija
public final class SessionManager implements SessionStore {
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();
    private final String baseUrl;
    private int generation;

    public SessionManager(Context context) {
        this(context, ApiClient.BASE_URL);
    }

    // ttestai gali naudoti atskira bandomaji serveri be nustatymo naudotoju sasajoje.
    SessionManager(Context context, String baseUrl) {
        this.baseUrl = ApiClient.normalizeBaseUrl(baseUrl);
        preferences = context.getApplicationContext().getSharedPreferences("user_session", Context.MODE_PRIVATE);
        String previousUrl = preferences.getString("api_url", preferences.getString("base_url", ""));
        if (!this.baseUrl.equals(previousUrl))
            clearSession();
        // Senas naudotojo nustatymas pasalinamas + api_url tik susieja sesija su serveriu.
        preferences.edit().remove("base_url").putString("api_url", this.baseUrl).apply();
    }

    public synchronized void saveUser(User user) {
        if (user == null || user.id <= 0)
            throw new IllegalArgumentException("Invalid server response.");
        preferences.edit().putString("user", gson.toJson(user)).apply();
    }

    public synchronized User getCurrentUser() {
        try {
            User user = gson.fromJson(preferences.getString("user", ""), User.class);
            return user != null && user.id > 0 ? user : null;
        } catch (RuntimeException e) {
            clearSession();
            return null;
        }
    }

    @Override
    public synchronized String getCookie() {
        return preferences.getString("cookie", "");
    }

    @Override
    public synchronized String getBaseUrl() {
        return baseUrl;
    }

    @Override
    public synchronized int generation() {
        return generation;
    }

    @Override
    public synchronized void saveCookie(String cookie, int requestGeneration) {
        if (generation == requestGeneration)
            preferences.edit().putString("cookie", cookie).apply();
    }

    @Override
    public synchronized void clearSession() {
        generation++;
        preferences.edit().remove("user").remove("cookie").apply();
    }
}
