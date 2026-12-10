package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.*;
import lt.veterinarija.app.ui.Labels;

import java.util.Locale;

public class ServiceDetailsActivity extends BaseActivity {
    private int serviceId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        serviceId = getIntent().getIntExtra("serviceId", 0);
        screen(getString(R.string.service_details), this::load);
        load();
    }

    private void load() {
        get("/services/" + serviceId, CareService.class, s -> {
            LinearLayout form = ui.column();
            form.addView(ui.heading(s.name));
            ui.label(form, Labels.text(s.description));
            ui.label(form,
                    Labels.name(this, s.type) + " · " + getString(R.string.price_format, s.price) + " · " + s.durationMinutes + " min.");
            ui.label(form, getString(R.string.service_location_summary, s.companyName, s.city, s.address, Labels.name(this, s.location)));
            ui.label(form, getString(R.string.service_pet_summary, Labels.names(this, s.petTypes), Labels.names(this, s.petSizes)));
            ui.label(form, getString(R.string.service_rating_summary, Labels.rating(this, s.rating, s.reviewCount), s.popularity));
            if (user().isClient() && s.active)
                ui.button(form, getString(R.string.choose_time_book), () -> openId(BookingActivity.class, "serviceId", s.id));
            ui.button(form, getString(R.string.company_profile_comments), () -> openId(ProfileActivity.class, "companyId", s.companyId));
            ui.label(form, getString(R.string.assigned_staff));
            for (Employee employee : s.employees)
                ui.button(form, employee.name, () -> openId(ProfileActivity.class, "employeeId", employee.id));
            body(ui.scroll(form));
        });
    }
}
