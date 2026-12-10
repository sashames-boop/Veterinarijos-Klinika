package lt.veterinarija.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.view.View;
import android.widget.*;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.*;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class BookingActivity extends BaseActivity {
    private int serviceId;
    private CareService service;
    private EditText date;
    private Spinner pet, size, employee, time;
    private Button reserve;
    private TextView hint;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        if (!user().isClient()) {
            finish();
            return;
        }
        serviceId = getIntent().getIntExtra("serviceId", 0);
        screen(getString(R.string.booking_title), this::load);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !busy())
            load();
    }

    private void load() {
        get("/services/" + serviceId, CareService.class, s -> {
            service = s;
            get("/pets", Pet[].class, this::showForm);
        });
    }

    private void showForm(Pet[] pets) {
        String previousDate = date == null ? (savedState == null ? null : savedState.getString("bookingDate")) : Ui.value(date);

        LinearLayout form = ui.column();
        form.addView(ui.heading(service.name));

        List<Pet> matching = new ArrayList<>();
        for (Pet p : pets)
            if (service.petTypes.contains(p.type))
                matching.add(p);

        if (matching.isEmpty()) {
            ui.label(form, getString(R.string.booking_no_pet));
            ui.button(form, getString(R.string.my_pets), () -> open(PetsActivity.class));
            body(ui.scroll(form));
            return;
        }
        pet = ui.spinner(form, "bookingPet", getString(R.string.booking_pet), matching);
        size = ui.codes(form, "bookingSize", getString(R.string.pet_size), service.petSizes.toArray(new String[0]), false);
        employee = ui.spinner(form, "bookingEmployee", getString(R.string.booking_employee), service.employees);
        date = ui.date(form, "bookingDate", getString(R.string.service_date), true);
        if (previousDate != null)
            date.setText(previousDate);
        date.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int after) {
            }

            public void onTextChanged(CharSequence s, int a, int before, int count) {
                invalidateTimes();
            }

            public void afterTextChanged(Editable e) {
            }
        });
        employee.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                invalidateTimes();
            }

            public void onNothingSelected(AdapterView<?> p) {
                invalidateTimes();
            }
        });
        ui.button(form, getString(R.string.show_times), this::loadTimes);
        hint = ui.label(form, getString(R.string.booking_instructions));
        time = ui.spinner(form, "bookingTime", getString(R.string.available_start_time), new ArrayList<String>());
        reserve = ui.button(form, getString(R.string.confirm_booking), this::book);
        reserve.setEnabled(false);
        body(ui.scroll(form));
    }

    private void invalidateTimes() {
        if (time != null)
            ui.choices(time, new ArrayList<String>());
        if (reserve != null)
            reserve.setEnabled(false);
    }

    private void loadTimes() {
        if (employee.getSelectedItem() == null)
            throw new IllegalArgumentException(getString(R.string.error_no_employee));

        String day = Ui.required(date, getString(R.string.date));
        try {
            java.time.LocalDate.parse(day);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(getString(R.string.error_select_date));
        }

        Employee selected = (Employee) employee.getSelectedItem();
        Map<String, String> query = new LinkedHashMap<>();
        query.put("date", day);
        query.put("employeeId", String.valueOf(selected.id));
        query.put("stepMinutes", "30");

        get("/services/" + serviceId + "/availability" + ApiClient.query(query), Availability[].class, entries -> {
            List<String> values = entries.length == 0 ? new ArrayList<>() : entries[0].times;
            ui.choices(time, values);
            reserve.setEnabled(!values.isEmpty());
            hint.setText(
                    values.isEmpty() ? getString(R.string.booking_no_times) : getString(R.string.available_times_count, values.size()));
        });
    }

    private void book() {
        if (pet.getSelectedItem() == null || employee.getSelectedItem() == null || time.getSelectedItem() == null)
            throw new IllegalArgumentException(getString(R.string.error_booking_selection));
        Pet selectedPet = (Pet) pet.getSelectedItem();
        Employee selectedEmployee = (Employee) employee.getSelectedItem();

        ui.confirm(getString(R.string.booking_confirmation, service.name, Ui.value(date), time.getSelectedItem()),
                () -> send("POST", "/registrations",
                        ApiClient.object("petId", selectedPet.id, "specialistId", selectedEmployee.id, "serviceId", serviceId, "petSize",
                                ui.code(size), "date", Ui.value(date), "time", time.getSelectedItem().toString()), response -> {
                            Registration registration = ApiClient.GSON.fromJson(response, Registration.class);
                            startActivity(new Intent(this, RegistrationDetailsActivity.class).putExtra("registrationId", registration.id));
                            finish();
                        }));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {

        if (date != null)
            out.putString("bookingDate", Ui.value(date));
        super.onSaveInstanceState(out);
    }
}
