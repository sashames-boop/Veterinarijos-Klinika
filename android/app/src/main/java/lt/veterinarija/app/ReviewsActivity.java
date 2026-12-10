package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.*;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class ReviewsActivity extends BaseActivity {
    private int registrationId, companyId, employeeId;
    private Registration registration;
    private Review ownReview;
    private InfoAdapter<Review> adapter;
    private Button write;
    private TextView averages;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        registrationId = getIntent().getIntExtra("registrationId", 0);
        companyId = getIntent().getIntExtra("companyId", 0);
        employeeId = getIntent().getIntExtra("employeeId", 0);
        screen(getString(R.string.reviews), this::load);
        LinearLayout root = ui.column();
        averages = ui.label(root, getString(R.string.ratings_loading));
        write = ui.button(root, getString(R.string.write_review), this::editor);
        write.setVisibility(android.view.View.GONE);
        adapter = new InfoAdapter<>(this, r -> new InfoAdapter.Row(r.authorName + " · " + r.rating + " / 5",
                Labels.name(this, r.target) + (r.petRating == null ? "" : getString(R.string.pet_behaviour_suffix, r.petRating)) + "\n" +
                        Labels.text(r.comment), Labels.date(r.createdAt) + (r.active ? "" : getString(R.string.hidden_suffix))));
        ListView list = ui.list(root, adapter, true);
        list.setOnItemClickListener((p, v, pos, id) -> safe(() -> {
            Review review = adapter.getItem(pos);
            if (review.authorId == user().id && registrationId > 0 && review.active)
                editor();
            else
                ui.details(review.authorName, Labels.text(review.comment));
        }));
        body(root);
        load();
    }

    private String path() {
        if (registrationId > 0)
            return "/registrations/" + registrationId;
        return companyId > 0 ? "/companies/" + companyId : "/employees/" + employeeId;
    }

    private void load() {
        write.setVisibility(android.view.View.GONE);
        if (registrationId > 0)
            get(path(), Registration.class, r -> {
                registration = r;
                loadReviews();
            });
        else
            loadReviews();
    }

    private void loadReviews() {
        get(path() + "/reviews", Review[].class, rows -> {
            ownReview = null;
            for (Review review : rows)
                if (review.authorId == user().id)
                    ownReview = review;
            adapter.replace(rows);
            if (registration != null && "COMPLETED".equals(registration.status) &&
                    (registration.isOwner(user()) || registration.isWorker(user()))) {
                write.setVisibility(android.view.View.VISIBLE);
                write.setText(ownReview == null ? getString(R.string.write_review) :
                        ownReview.active ? getString(R.string.edit_own_review) : getString(R.string.own_review_hidden));
                write.setEnabled(ownReview == null || ownReview.active);
            }
            if (registrationId > 0)
                get(path() + "/ratings", BookingRatings.class, r -> averages.setText(
                        getString(R.string.booking_ratings, Labels.rating(this, r.employee), Labels.rating(this, r.company),
                                Labels.rating(this, r.client), Labels.rating(this, r.pet))));
            else
                get(path() + "/rating", RatingSummary.class, r -> averages.setText(Labels.rating(this, r)));
        });
    }

    private void editor() {
        if (registration == null || !"COMPLETED".equals(registration.status))
            throw new IllegalArgumentException(getString(R.string.error_review_state));
        boolean worker = registration.isWorker(user());
        Review existing = ownReview;
        if (existing != null && !existing.active)
            throw new IllegalArgumentException(getString(R.string.error_review_hidden));
        LinearLayout form = ui.column();
        Spinner target = ui.codes(form, "reviewTarget", getString(R.string.review_target),
                worker ? new String[]{"CLIENT"} : new String[]{"EMPLOYEE", "COMPANY"}, false);
        if (existing != null) {
            ui.selectCode(target, existing.target);
            target.setEnabled(false);
        }
        Spinner rating = ui.spinner(form, "reviewRating", getString(R.string.review_rating), Arrays.asList(1, 2, 3, 4, 5));
        Spinner petRating = worker ? ui.spinner(form, "petRating", getString(R.string.pet_rating), Arrays.asList(1, 2, 3, 4, 5)) : null;
        EditText text = ui.area(form, "reviewComment", getString(R.string.review_comment));
        if (existing != null) {
            rating.setSelection(existing.rating - 1);
            text.setText(existing.comment);
            if (petRating != null && existing.petRating != null)
                petRating.setSelection(existing.petRating - 1);
        }
        androidx.appcompat.app.AlertDialog[] editor = new androidx.appcompat.app.AlertDialog[1];
        if (existing != null)
            ui.button(form, getString(R.string.delete_review), () -> ui.confirm(getString(R.string.delete_review_confirmation),
                    () -> send("DELETE", "/reviews/" + existing.id, null, r -> {
                        if (editor[0] != null)
                            editor[0].dismiss();
                        message(getString(R.string.review_hidden));
                        load();
                    })));
        editor[0] = ui.dialog(existing == null ? getString(R.string.new_review) : getString(R.string.edit_review), form,
                getString(R.string.save), dialog -> {
                    send(existing == null ? "POST" : "PUT", existing == null ? path() + "/reviews" : "/reviews/" + existing.id,
                            ApiClient.object("target", ui.code(target), "rating", rating.getSelectedItem(), "petRating",
                                    petRating == null ? null : petRating.getSelectedItem(), "comment", Ui.value(text)), r -> {
                                dialog.dismiss();
                                load();
                            });
                });
    }
}
