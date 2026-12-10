package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.Registration;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class RegistrationsActivity extends BaseActivity {
    private InfoAdapter<Registration> adapter;
    private Registration[] loaded = new Registration[0];
    private EditText name;
    private Spinner status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        screen(getString(R.string.my_registrations), this::load);
        LinearLayout root = ui.column();
        name = ui.textField(root, "registrationSearch", getString(R.string.pet_name));
        status = ui.codes(root, "statusFilter", getString(R.string.status), Labels.STATUSES, true);
        ui.button(root, getString(R.string.search), this::load);
        adapter = new InfoAdapter<>(this,
                r -> new InfoAdapter.Row(Labels.text(r.serviceName), r.date + " " + r.time + "\n" + r.petName + " · " + r.specialistName,
                        Labels.name(this, r.status) + " · #" + r.id));
        ListView list = ui.list(root, adapter, true);
        list.setOnItemClickListener((p, v, position, id) -> safe(
                () -> openId(RegistrationDetailsActivity.class, "registrationId", adapter.getItem(position).id)));
        body(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && !busy())
            load();
    }

    private void load() {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("name", Ui.value(name));
        get("/registrations" + ApiClient.query(query), Registration[].class, rows -> {
            loaded = rows;
            List<Registration> filtered = new ArrayList<>();
            for (Registration r : rows)
                if (ui.code(status).isEmpty() || ui.code(status).equals(r.status))
                    filtered.add(r);
            filtered.sort(Comparator.comparing((Registration r) -> r.date + " " + r.time).reversed());
            adapter.replace(filtered);
        });
    }
}
