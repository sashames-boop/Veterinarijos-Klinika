package lt.veterinarija.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import lt.veterinarija.app.model.ApiModels.User;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.Ui;

public class LoginActivity extends BaseActivity {
    @Override
    protected boolean requiresLogin() {
        return false;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (session.getCurrentUser() != null && !session.getCookie().isEmpty()) {
            home();
            return;
        }
        setContentView(R.layout.activity_login);
        insets();
        EditText username = findViewById(R.id.usernameField), password = findViewById(R.id.passwordField);

        findViewById(R.id.loginButton).setOnClickListener(v -> safe(() -> {
            String name = Ui.required(username, getString(R.string.login_name)), secret = password.getText().toString();

            if (secret.isEmpty())
                throw new IllegalArgumentException(getString(R.string.error_password_empty));
            session.clearSession();

            request(() -> api.request("POST", "/login", ApiClient.object("username", name, "password", secret)), response -> {
                User user = ApiClient.GSON.fromJson(response, User.class);
                password.setText("");
                if (user == null || !user.isMobileUser()) {
                    send("POST", "/logout", null, r -> {
                        session.clearSession();
                        error(getString(R.string.desktop_accounts_only));
                    });
                    return;
                }
                session.saveUser(user);
                home();
            });
        }));
        findViewById(R.id.registerButton).setOnClickListener(v -> safe(() -> open(RegisterActivity.class)));
    }

    private void home() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
