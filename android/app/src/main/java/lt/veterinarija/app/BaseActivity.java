package lt.veterinarija.app;

import android.content.Intent;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;

import java.util.*;
import java.util.concurrent.*;

import lt.veterinarija.app.model.ApiModels.User;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.Ui;

public abstract class BaseActivity extends AppCompatActivity {
    protected SessionManager session;
    protected ApiClient api;
    protected Ui ui;
    protected Bundle savedState;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Map<View, Boolean> disabled = new IdentityHashMap<>();
    private int pending;

    @Override
    protected void attachBaseContext(Context base) {
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.setLocales(new android.os.LocaleList(Locale.ENGLISH));
        super.attachBaseContext(base.createConfigurationContext(configuration));
    }

    protected boolean requiresLogin() {
        return true;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        savedState = state;
        session = ((VetApplication) getApplication()).session;
        api = ((VetApplication) getApplication()).api;
        ui = new Ui(this);
        if (requiresLogin() && (session.getCurrentUser() == null || session.getCookie().isEmpty()))
            login();
    }

    protected void screen(String title, Runnable refresh) {
        setContentView(R.layout.activity_screen);
        ((TextView) findViewById(R.id.screenTitle)).setText(title);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.refreshButton).setVisibility(refresh == null ? View.GONE : View.VISIBLE);
        if (refresh != null)
            findViewById(R.id.refreshButton).setOnClickListener(v -> safe(refresh));
        insets();
    }

    protected void insets() {
        View root = findViewById(R.id.screenRoot);

        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowCompat.getInsetsController(getWindow(), root).setAppearanceLightNavigationBars(true);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets keyboard = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard.bottom));
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    protected void body(View view) {
        FrameLayout content = findViewById(R.id.screenContent);
        content.removeAllViews();
        content.addView(view);
    }

    public User user() {
        return session.getCurrentUser();
    }

    public boolean busy() {
        return pending > 0;
    }

    public void safe(Runnable action) {
        if (busy() || isFinishing())
            return;
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
        }
    }

    public interface Work<T> {
        T run() throws Exception;
    }

    public interface Result<T> {
        void accept(T value);
    }

    protected <T> void request(Work<T> work, Result<T> success) {
        request(work, success, false);
    }

    protected <T> void request(Work<T> work, Result<T> success, boolean quiet) {
        if (isFinishing() || isDestroyed())
            return;
        begin();
        executor.execute(() -> {
            try {
                T value = work.run();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed())
                        return;
                    end();
                    try {
                        success.accept(value);
                    } catch (RuntimeException e) {
                        error(getString(R.string.error_server_data));
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed())
                        return;
                    end();
                    if (e instanceof ApiClient.ApiException apiError &&
                            (apiError.status == 401 || apiError.status == 403 && apiError.getMessage().contains("account is blocked")) &&
                            requiresLogin()) {
                        session.clearSession();
                        login();
                    } else {
                        String message = e instanceof java.net.ConnectException || e instanceof java.net.SocketTimeoutException ||
                                e instanceof java.net.UnknownHostException ? getString(R.string.error_connection) : e.getMessage();
                        status(message == null ? getString(R.string.error_request) : message);
                        if (!quiet)
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    protected <T> void get(String path, Class<T> type, Result<T> result) {
        request(() -> api.get(path, type), result);
    }

    protected void send(String method, String path, Object body, Result<String> result) {
        request(() -> api.request(method, path, body), result);
    }

    public void status(String text) {
        TextView field = findViewById(R.id.statusText);
        if (field != null) {
            field.setText(text);
            field.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    public void error(String text) {
        status(text);
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    public void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    protected void open(Class<?> activity) {
        startActivity(new Intent(this, activity));
    }

    protected void openId(Class<?> activity, String key, int id) {
        startActivity(new Intent(this, activity).putExtra(key, id));
    }

    protected void login() {
        startActivity(new Intent(this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    private void begin() {
        if (pending++ == 0) {
            status(null);
            View loading = findViewById(R.id.loading);
            if (loading != null)
                loading.setVisibility(View.VISIBLE);
            disable(findViewById(R.id.screenRoot));
        }
    }

    private void disable(View view) {
        if (view == null)
            return;
        if (view instanceof Button || view instanceof EditText || view instanceof Spinner) {
            disabled.put(view, view.isEnabled());
            view.setEnabled(false);
        }
        if (view instanceof ViewGroup group)
            for (int i = 0; i < group.getChildCount(); i++)
                disable(group.getChildAt(i));
    }

    private void end() {
        if (--pending == 0) {
            View loading = findViewById(R.id.loading);
            if (loading != null)
                loading.setVisibility(View.GONE);
            for (var entry : disabled.entrySet())
                entry.getKey().setEnabled(entry.getValue());
            disabled.clear();
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
