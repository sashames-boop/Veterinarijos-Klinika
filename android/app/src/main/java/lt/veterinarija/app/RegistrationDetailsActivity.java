package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.*;
import lt.veterinarija.app.ui.Labels;

public class RegistrationDetailsActivity extends BaseActivity {
    private int registrationId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        registrationId = getIntent().getIntExtra("registrationId", 0);
        screen(getString(R.string.registration_title), this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !busy())
            load();
    }

    private void load() {
        get("/registrations/" + registrationId, Registration.class, r -> {
            LinearLayout form = ui.column();
            form.addView(ui.heading(Labels.text(r.serviceName)));
            ui.label(form, getString(R.string.registration_status, r.date, r.time, Labels.name(this, r.status)));
            ui.label(form, getString(R.string.registration_participants, r.petName, r.clientName, r.specialistName));
            ui.label(form, getString(R.string.execution_times, Labels.date(r.startedAt), Labels.date(r.finishedAt)));
            if (r.isWorker(user()) && "PENDING".equals(r.status))
                ui.button(form, getString(R.string.confirm_registration), () -> change("confirm"));
            if ((r.isWorker(user()) || r.isOwner(user())) && r.canCancel())
                ui.button(form, getString(R.string.cancel_registration),
                        () -> ui.confirm(getString(R.string.cancel_registration_confirmation), () -> change("cancel")));
            Button chat = ui.button(form, getString(R.string.messages), () -> openId(ChatActivity.class, "registrationId", registrationId));
            ui.button(form, r.isWorker(user()) ? getString(R.string.execution_title) : getString(R.string.execution_details),
                    () -> openId(ExecutionActivity.class, "registrationId", registrationId));
            ui.button(form, getString(R.string.reviews_ratings), () -> openId(ReviewsActivity.class, "registrationId", registrationId));
            if (r.specialistId != null)
                ui.button(form, getString(R.string.employee_profile), () -> openId(ProfileActivity.class, "employeeId", r.specialistId));
            if (r.serviceId != null)
                ui.button(form, getString(R.string.service_details), () -> openId(ServiceDetailsActivity.class, "serviceId", r.serviceId));
            body(ui.scroll(form));
            get("/registrations/" + registrationId + "/messages/unread-count", Count.class, count -> chat.setText(
                    count.count > 0 ? getString(R.string.messages_with_unread, count.count) : getString(R.string.messages)));
        });
    }

    private void change(String action) {
        send("POST", "/registrations/" + registrationId + "/" + action, null, r -> load());
    }
}
