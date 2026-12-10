package lt.veterinarija.app;

import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.Ui;

public class RegisterActivity extends BaseActivity {
    @Override
    protected boolean requiresLogin() {
        return false;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        screen(getString(R.string.register_title), null);
        LinearLayout form = ui.column();
        ui.label(form, getString(R.string.register_instructions));
        EditText name = ui.textField(form, "name", getString(R.string.full_name));
        EditText phone = ui.field(form, "phone", getString(R.string.phone_hint), InputType.TYPE_CLASS_PHONE);
        EditText email = ui.field(form, "email", getString(R.string.email),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText username = ui.textField(form, "username", getString(R.string.username_hint));
        EditText password = ui.field(form, "password", getString(R.string.password_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText confirm = ui.field(form, "confirm", getString(R.string.confirm_password),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setSaveEnabled(false);
        confirm.setSaveEnabled(false);
        ui.button(form, getString(R.string.create_account_action), () -> {
            String n = Ui.required(name, getString(R.string.name)), p = Ui.required(phone, getString(R.string.phone)), e = Ui.required(
                    email, getString(R.string.email_required)), u = Ui.required(username, getString(R.string.username_required));
            String secret = password.getText().toString();
            if (n.length() < 3 || n.length() > 50)
                throw new IllegalArgumentException(getString(R.string.error_name_length));
            if (!p.matches("\\+[0-9]{11}"))
                throw new IllegalArgumentException(getString(R.string.error_phone_format));
            if (u.length() < 3 || u.length() > 20)
                throw new IllegalArgumentException(getString(R.string.error_username_length));
            if (secret.length() < 6 || secret.length() > 72)
                throw new IllegalArgumentException(getString(R.string.error_password_length));
            if (!secret.equals(confirm.getText().toString()))
                throw new IllegalArgumentException(getString(R.string.error_password_match));
            send("POST", "/clients", ApiClient.object("name", n, "phone", p, "email", e, "username", u, "password", secret), r -> {
                password.setText("");
                confirm.setText("");
                message(getString(R.string.account_created));
                finish();
            });
        });
        body(ui.scroll(form));
    }
}
