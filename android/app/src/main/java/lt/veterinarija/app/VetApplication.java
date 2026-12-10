package lt.veterinarija.app;

import android.app.Application;
import lt.veterinarija.app.network.ApiClient;

public final class VetApplication extends Application {
    public SessionManager session;
    public ApiClient api;

    @Override
    public void onCreate() {
        super.onCreate();
        session = new SessionManager(this);
        api = new ApiClient(session);
    }
}
