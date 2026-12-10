package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import com.google.gson.*;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.CareService;
import lt.veterinarija.app.model.ServiceFilters;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class ServicesActivity extends BaseActivity {
    private final Map<String, String> filters = new LinkedHashMap<>();
    private InfoAdapter<CareService> adapter;
    private EditText name;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        if (state != null) {
            JsonObject saved = JsonParser.parseString(state.getString("filters", "{}")).getAsJsonObject();
            for (var entry : saved.entrySet())
                filters.put(entry.getKey(), entry.getValue().getAsString());
        }
        screen(user().isClient() ? getString(R.string.service_search) : getString(R.string.assigned_services), this::load);
        LinearLayout root = ui.column();
        name = ui.textField(root, "searchName", getString(R.string.search_name));
        name.setText(filters.get("name"));
        ui.button(root, getString(R.string.search), this::load);
        ui.button(root, getString(R.string.filter_sort), this::editFilters);
        adapter = new InfoAdapter<>(this, s -> new InfoAdapter.Row(s.name,
                Labels.name(this, s.type) + " · " + s.companyName + "\n" + s.city + " · " + getString(R.string.price_format, s.price) +
                        " · " + s.durationMinutes + " min.",
                Labels.rating(this, s.rating, s.reviewCount) + (s.distanceKm == null ? "" : " · " + s.distanceKm + " km") +
                        (s.available == null ? "" :
                                s.available ? getString(R.string.available_suffix) : getString(R.string.unavailable_suffix)) +
                        (s.active ? "" : getString(R.string.inactive_suffix))));
        ListView list = ui.list(root, adapter, true);
        list.setOnItemClickListener(
                (p, v, position, id) -> safe(() -> openId(ServiceDetailsActivity.class, "serviceId", adapter.getItem(position).id)));
        body(root);
        load();
    }

    private void load() {
        filters.put("name", Ui.value(name));
        ServiceFilters.validate(filters);
        get("/services" + ApiClient.query(filters), CareService[].class, adapter::replace);
    }

    private void editFilters() {
        LinearLayout form = ui.column();
        Map<String, EditText> fields = new LinkedHashMap<>();
        Map<String, Spinner> codes = new LinkedHashMap<>();
        codes.put("type", ui.codes(form, "filterType", getString(R.string.service_type), Labels.SERVICE_TYPES, true));
        fields.put("minPrice", ui.number(form, "minPrice", getString(R.string.min_price), true));
        fields.put("maxPrice", ui.number(form, "maxPrice", getString(R.string.max_price), true));
        fields.put("city", ui.textField(form, "city", getString(R.string.city)));
        fields.put("latitude", ui.number(form, "latitude", getString(R.string.latitude), true));
        fields.put("longitude", ui.number(form, "longitude", getString(R.string.longitude), true));
        fields.put("maxDistanceKm", ui.number(form, "maxDistanceKm", getString(R.string.distance_company), true));
        fields.put("date", ui.date(form, "filterDate", getString(R.string.date_label), false));
        fields.put("time", ui.time(form, "filterTime", getString(R.string.time_label)));
        codes.put("petType", ui.codes(form, "filterPetType", getString(R.string.pet_species), Labels.PET_TYPES, true));
        codes.put("petSize", ui.codes(form, "filterPetSize", getString(R.string.pet_size), Labels.PET_SIZES, true));
        fields.put("minDurationMinutes", ui.number(form, "minDuration", getString(R.string.min_duration), false));
        fields.put("maxDurationMinutes", ui.number(form, "maxDuration", getString(R.string.max_duration), false));
        fields.put("minRating", ui.number(form, "minRating", getString(R.string.min_rating), true));
        codes.put("location", ui.codes(form, "filterLocation", getString(R.string.service_location), Labels.LOCATIONS, true));
        Spinner availability = ui.spinner(form, "available", getString(R.string.availability),
                Arrays.asList(new Labels.Choice("", getString(R.string.all)), new Labels.Choice("true", getString(R.string.available_only)),
                        new Labels.Choice("false", getString(R.string.unavailable_only))));
        codes.put("available", availability);
        codes.put("sort", ui.codes(form, "sort", getString(R.string.sort_by),
                new String[]{"name", "price", "priceDesc", "distance", "rating", "popularity"}, false));
        for (var entry : fields.entrySet())
            entry.getValue().setText(filters.get(entry.getKey()));
        for (var entry : codes.entrySet())
            ui.selectCode(entry.getValue(), filters.getOrDefault(entry.getKey(), ""));
//        ui.label(form,getString(R.string.filter_instructions));
        ui.button(form, getString(R.string.clear_filters), () -> {
            for (EditText field : fields.values())
                field.setText("");
            for (Spinner spinner : codes.values())
                spinner.setSelection(0);
        });

        ui.dialog(getString(R.string.search_filters), form, getString(R.string.apply), dialog -> {
            Map<String, String> selected = new LinkedHashMap<>();
            for (var entry : fields.entrySet())
                selected.put(entry.getKey(), Ui.value(entry.getValue()).replace(',', '.'));
            selected.put("city", Ui.value(fields.get("city")));
            for (var entry : codes.entrySet())
                selected.put(entry.getKey(), ui.code(entry.getValue()));
            ServiceFilters.validate(selected);
            filters.clear();
            filters.putAll(selected);
            dialog.dismiss();
            load();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        out.putString("filters", ApiClient.GSON.toJson(filters));
        super.onSaveInstanceState(out);
    }
}
