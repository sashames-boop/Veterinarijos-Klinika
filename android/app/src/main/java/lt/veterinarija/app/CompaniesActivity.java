package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.Company;
import lt.veterinarija.app.ui.InfoAdapter;

public class CompaniesActivity extends BaseActivity {
    private InfoAdapter<Company> adapter;

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);
        if (isFinishing())
            return;

        screen(getString(R.string.companies_title), this::load);
        LinearLayout root = ui.column();

        adapter = new InfoAdapter<>(this, c -> new InfoAdapter.Row(c.name, c.city + "\n" + c.address, getString(R.string.company_actions)));

        ListView list = ui.list(root, adapter, true);
        list.setOnItemClickListener((p, v, pos, id) -> safe(() -> openId(ProfileActivity.class, "companyId", adapter.getItem(pos).id)));

        body(root);
        load();
    }

    private void load() {
        get("/companies", Company[].class, adapter::replace);
    }
}
