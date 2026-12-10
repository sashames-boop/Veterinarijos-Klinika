package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import lt.veterinarija.app.model.ApiModels.Pet;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

import java.util.*;

public class PetFormActivity extends BaseActivity {
    private int petId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        if (!user().isClient()) {
            finish();
            return;
        }
        petId = getIntent().getIntExtra("petId", 0);
        screen(petId == 0 ? getString(R.string.pet_create_title) : getString(R.string.pet_edit_title), null);
        LinearLayout form = ui.column();
        EditText name = ui.textField(form, "petName", getString(R.string.pet_name));
        Spinner type = ui.codes(form, "petType", getString(R.string.species), Labels.PET_TYPES, false);
        EditText age = ui.number(form, "age", getString(R.string.age_years), false), weight = ui.number(form, "weight",
                getString(R.string.weight_kg), true);
        ui.button(form, getString(R.string.save), () -> {
            String n = Ui.required(name, getString(R.string.name));
            int years;
            double kilos;
            try {
                years = Integer.parseInt(Ui.required(age, getString(R.string.age)));
                kilos = Double.parseDouble(Ui.required(weight, getString(R.string.weight)).replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(getString(R.string.error_pet_numbers));
            }
            if (years < 0 || !Double.isFinite(kilos) || kilos <= 0)
                throw new IllegalArgumentException(getString(R.string.error_pet_values));
            send(petId == 0 ? "POST" : "PUT", petId == 0 ? "/pets" : "/pets/" + petId,
                    ApiClient.object("name", n, "type", ui.code(type), "age", years, "weight", kilos), r -> {
                        message(getString(R.string.saved));
                        finish();
                    });
        });
        if (petId > 0) {
            ui.button(form, getString(R.string.delete_pet), () -> ui.confirm(getString(R.string.delete_pet_confirmation),
                    () -> send("DELETE", "/pets/" + petId, null, r -> finish())));
            get("/pets/" + petId, Pet.class, p -> {
                if (savedState == null) {
                    name.setText(p.name);
                    ui.selectCode(type, p.type);
                    age.setText(String.valueOf(p.age));
                    weight.setText(String.valueOf(p.weight));
                }
            });
        }
        body(ui.scroll(form));
    }
}
