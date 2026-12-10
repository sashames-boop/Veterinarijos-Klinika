package lt.veterinarija.app;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.User;

public class MainActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        screen(getString(R.string.app_name), this::load);
        findViewById(R.id.backButton).setVisibility(View.GONE);
        render(user());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !busy())
            load();
    }

    private void load() {
        get("/me", User.class, user -> {
            if (!user.isMobileUser()) {
                session.clearSession();
                login();
                return;
            }
            session.saveUser(user);
            render(user);
        });
    }

    private void render(User user) {
        LinearLayout menu = ui.column();
        menu.addView(ui.heading(getString(R.string.welcome, user.name)));
        ui.label(menu, lt.veterinarija.app.ui.Labels.name(this, user.type));
        if (user.isClient()) {
            ui.button(menu, getString(R.string.find_services), () -> open(ServicesActivity.class));
            ui.button(menu, getString(R.string.my_pets), () -> open(PetsActivity.class));
        } else {
            ui.button(menu, getString(R.string.my_services), () -> open(ServicesActivity.class));
            ui.button(menu, getString(R.string.my_schedule), () -> open(WorkScheduleActivity.class));
            ui.button(menu, getString(R.string.my_profile), () -> openId(ProfileActivity.class, "employeeId", user.id));
        }
        ui.button(menu, getString(R.string.my_registrations), () -> open(RegistrationsActivity.class));
        ui.button(menu, getString(R.string.company_profiles), () -> open(CompaniesActivity.class));
        ui.button(menu, getString(R.string.sign_out), () -> {
            request(() -> {
                try {
                    api.request("POST", "/logout", null);
                } catch (java.io.IOException ignored) {
                } finally {
                    session.clearSession();
                }
                return true;
            }, r -> login());
        });
        body(ui.scroll(menu));
    }
}
