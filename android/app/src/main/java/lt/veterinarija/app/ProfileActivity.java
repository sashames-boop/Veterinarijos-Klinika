package lt.veterinarija.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.*;
import lt.veterinarija.app.ui.Labels;

public class ProfileActivity extends BaseActivity {
    private int companyId, employeeId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        companyId = getIntent().getIntExtra("companyId", 0);
        employeeId = getIntent().getIntExtra("employeeId", 0);
        screen(getString(R.string.profile_title), this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !busy())
            load();
    }

    private void load() {
        if (companyId > 0)
            get("/companies/" + companyId, Company.class, c -> show(c.name, c.city + "\n" + c.address));
        else
            get("/employees/" + employeeId, Employee.class, e -> show(e.name,
                    Labels.name(this, e.type) + "\n" + Labels.text(e.specialization) + "\n" + e.companyName + " · " + e.city));
    }

    private String path() {
        return companyId > 0 ? "/companies/" + companyId : "/employees/" + employeeId;
    }

    private void show(String name, String description) {
        LinearLayout form = ui.column();
        form.addView(ui.heading(name));
        ui.label(form, description);
        TextView rating = ui.label(form, getString(R.string.rating_loading));
        ui.button(form, getString(R.string.reviews), () -> openTarget(ReviewsActivity.class));
        ui.button(form, getString(R.string.profile_comments), () -> openTarget(CommentsActivity.class));
        body(ui.scroll(form));
        get(path() + "/rating", RatingSummary.class, r -> rating.setText(getString(R.string.rating_label, Labels.rating(this, r))));
    }

    private void openTarget(Class<?> screen) {
        Intent intent = new Intent(this, screen);
        intent.putExtra(companyId > 0 ? "companyId" : "employeeId", companyId > 0 ? companyId : employeeId);
        startActivity(intent);
    }
}
