package lt.veterinarija.app.network;

public interface SessionStore {
    String getBaseUrl();

    String getCookie();

    int generation();

    void saveCookie(String cookie, int generation);

    void clearSession();
}
