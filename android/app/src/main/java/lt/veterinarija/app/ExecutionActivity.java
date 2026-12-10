package lt.veterinarija.app;

import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.*;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class ExecutionActivity extends BaseActivity {
    private int registrationId;
    private Registration registration;
    private EditText actions, distance;
    private Spinner fed;
    private LinearLayout attachments;
    private boolean walking, restoreDraft;
    private final ActivityResultLauncher<String> picker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
        if (uri != null)
            safe(() -> upload(uri));
    });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;

        restoreDraft = state != null && state.containsKey("executionActions");

        registrationId = getIntent().getIntExtra("registrationId", 0);
        screen(getString(R.string.execution_title), this::load);
        load();
    }

    private void load() {
        get("/registrations/" + registrationId, Registration.class, r -> {
            registration = r;
            walking = "WALKING".equals(r.serviceType) || r.serviceType == null && r.distanceKm != null;
            showForm();
        });
    }

    private boolean editable() {
        return registration.isWorker(user()) && "IN_PROGRESS".equals(registration.status);
    }

    private void showForm() {
        actions = null;
        distance = null;
        fed = null;

        LinearLayout form = ui.column();
        form.addView(ui.heading(Labels.text(registration.serviceName)));

        ui.label(form, getString(R.string.execution_summary, Labels.name(this, registration.status), Labels.date(registration.startedAt),
                Labels.date(registration.finishedAt)));

        if (registration.isWorker(user()) && "CONFIRMED".equals(registration.status))
            ui.button(form, getString(R.string.start_service), () -> send("POST", path() + "/start", null, r -> load()));

        if (editable()) {
            actions = ui.area(form, "executionActions", getString(R.string.actions));

            actions.setText(restoreDraft ? savedState.getString("executionActions") : registration.actions);
            if (walking) {
                distance = ui.number(form, "executionDistance", getString(R.string.distance_km), true);
                distance.setText(restoreDraft ? savedState.getString("executionDistance") :
                        registration.distanceKm == null ? "" : registration.distanceKm.toString());
            }
            fed = ui.spinner(form, "executionFed", getString(R.string.fed_question),
                    Arrays.asList(new Labels.Choice("", getString(R.string.not_recorded)),
                            new Labels.Choice("true", getString(R.string.yes)), new Labels.Choice("false", getString(R.string.no))));
            ui.selectCode(fed,
                    restoreDraft ? savedState.getString("executionFed", "") : registration.fed == null ? "" : registration.fed.toString());
            restoreDraft = false;

            ui.button(form, getString(R.string.save_execution), () -> save(false));
            ui.button(form, getString(R.string.save_and_complete),
                    () -> ui.confirm(getString(R.string.complete_confirmation), () -> save(true)));
            ui.button(form, getString(R.string.add_photo), () -> picker.launch("image/*"));

            ui.button(form, getString(R.string.report_incident), this::addIncident);
        } else {
            ui.label(form, getString(R.string.actions_summary, Labels.text(registration.actions)));
            if (registration.distanceKm != null)
                ui.label(form, getString(R.string.distance_summary, String.valueOf(registration.distanceKm)));
            ui.label(form, getString(R.string.fed_summary, registration.fed == null ? getString(R.string.not_recorded) :
                    registration.fed ? getString(R.string.yes) : getString(R.string.no)));
        }
        attachments = ui.column();
        form.addView(attachments);
        body(ui.scroll(form));
        loadAttachments();
    }

    private String path() {
        return "/registrations/" + registrationId;
    }

    private void save(boolean complete) {
        if (!editable())
            throw new IllegalArgumentException(getString(R.string.error_execution_read_only));

        Double km = null;
        if (distance != null && !Ui.value(distance).isEmpty()) {

            try {
                km = Double.parseDouble(Ui.value(distance).replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(getString(R.string.error_distance));
            }
            if (!Double.isFinite(km) || km < 0)
                throw new IllegalArgumentException(getString(R.string.error_distance_negative));

        }
        String choice = ui.code(fed);
        send("PUT", path() + "/execution",
                ApiClient.object("actions", Ui.value(actions), "distanceKm", km, "fed", choice.isEmpty() ? null : Boolean.valueOf(choice)),
                r -> {
                    if (complete)
                        send("POST", path() + "/complete", null, done -> {
                            message(getString(R.string.service_completed));
                            load();
                        });
                    else {
                        message(getString(R.string.saved));
                        load();
                    }
                });
    }

    private void addIncident() {
        LinearLayout form = ui.column();
        EditText comment = ui.area(form, "incidentComment", getString(R.string.incident_hint));

        ui.dialog(getString(R.string.incident), form, getString(R.string.report), dialog -> send("POST", path() + "/incidents",
                ApiClient.object("comment", Ui.required(comment, getString(R.string.incident_description))), r -> {
                    dialog.dismiss();
                    loadAttachments();
                }));
    }

    private void upload(Uri uri) {
        if (!editable())
            throw new IllegalArgumentException(getString(R.string.error_upload_state));
        request(() -> api.upload(registrationId, PhotoPreparation.jpeg(getContentResolver(), uri)), r -> {
            message(getString(R.string.photo_uploaded));
            loadAttachments();
        });
    }

    private void loadAttachments() {
        LinearLayout container = attachments;
        container.removeAllViews();
        container.addView(ui.heading(getString(R.string.photos)));

        LinearLayout photos = ui.column();
        container.addView(photos);

        get(path() + "/photos", Photo[].class, values -> {
            if (values.length == 0)
                ui.label(photos, getString(R.string.no_photos));
            for (Photo photo : values) {
                ui.button(photos, getString(R.string.photo_item, photo.id, photo.uploadedByName, Labels.date(photo.createdAt)),
                        () -> openId(PhotoActivity.class, "photoId", photo.id));

                if (photo.uploadedById == user().id)
                    ui.button(photos, getString(R.string.remove_photo, photo.id),
                            () -> ui.confirm(getString(R.string.delete_photo_confirmation),
                                    () -> send("DELETE", "/photos/" + photo.id, null, r -> loadAttachments())));
            }
        });

        container.addView(ui.heading(getString(R.string.incidents)));
        LinearLayout incidents = ui.column();
        container.addView(incidents);

        get(path() + "/incidents", Incident[].class, values -> {
            if (values.length == 0)
                ui.label(incidents, getString(R.string.no_incidents));

            for (Incident incident : values)
                ui.label(incidents, Labels.name(this, incident.status) + " · " + Labels.date(incident.createdAt) + "\n" + incident.comment);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        if (actions != null) {
            out.putString("executionActions", Ui.value(actions));
            out.putString("executionDistance", distance == null ? "" : Ui.value(distance));
            out.putString("executionFed", ui.code(fed));
        }
        super.onSaveInstanceState(out);
    }
}
