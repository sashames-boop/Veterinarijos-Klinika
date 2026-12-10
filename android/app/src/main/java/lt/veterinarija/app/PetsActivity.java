package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.Pet;
import lt.veterinarija.app.ui.*;

public class PetsActivity extends BaseActivity {
    private InfoAdapter<Pet> adapter;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        if (!user().isClient()) {
            finish();
            return;
        }
        screen(getString(R.string.my_pets), this::load);
        LinearLayout root = ui.column();
        ui.button(root, getString(R.string.add_pet), () -> open(PetFormActivity.class));
        adapter = new InfoAdapter<>(this, p -> new InfoAdapter.Row(p.name,
                getString(R.string.pet_summary, Labels.name(this, p.type), p.age, String.valueOf(p.weight)),
                getString(R.string.tap_to_edit)));
        ListView list = ui.list(root, adapter, true);
        list.setOnItemClickListener(
                (parent, view, position, id) -> safe(() -> openId(PetFormActivity.class, "petId", adapter.getItem(position).id)));
        body(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null)
            load();
    }

    private void load() {
        get("/pets", Pet[].class, adapter::replace);
    }
}
