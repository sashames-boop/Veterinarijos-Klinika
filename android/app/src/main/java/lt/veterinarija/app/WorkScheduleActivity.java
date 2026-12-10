package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;

import java.time.*;

import lt.veterinarija.app.model.ApiModels.WorkSchedule;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class WorkScheduleActivity extends BaseActivity {
    private InfoAdapter<WorkSchedule> adapter;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing())
            return;
        if (!user().isEmployee()) {
            finish();
            return;
        }
        screen(getString(R.string.my_schedule), this::load);
        LinearLayout root = ui.column();
        ui.button(root, getString(R.string.add_work_day), () -> editor(null));
        ui.label(root, getString(R.string.break_notice));
        adapter = new InfoAdapter<>(this, w -> new InfoAdapter.Row(Labels.name(this, w.dayOfWeek),
                getString(R.string.work_day_summary, w.startTime, w.endTime, w.capacity),
                w.breakStart == null ? getString(R.string.no_break) : getString(R.string.break_summary, w.breakStart, w.breakEnd)));
        ListView list = ui.list(root, adapter, true);
        list.setOnItemClickListener((p, v, pos, id) -> safe(() -> {
            WorkSchedule schedule = adapter.getItem(pos);
            new AlertDialog.Builder(this).setTitle(Labels.name(this, schedule.dayOfWeek)).setItems(
                    new String[]{getString(R.string.edit), getString(R.string.remove)}, (d, index) -> safe(() -> {
                        if (index == 0)
                            editor(schedule);
                        else
                            ui.confirm(getString(R.string.remove_work_day),
                                    () -> send("DELETE", path() + "/" + schedule.id, null, r -> load()));
                    })).show();
        }));
        body(root);
        load();
    }

    private String path() {
        return "/employees/" + user().id + "/schedule";
    }

    private void load() {
        get(path(), WorkSchedule[].class, adapter::replace);
    }

    private void editor(WorkSchedule existing) {
        LinearLayout form = ui.column();
        Spinner day = ui.codes(form, "workDay", getString(R.string.week_day), Labels.DAYS, false);
        EditText start = ui.time(form, "workStart", getString(R.string.work_start)), end = ui.time(form, "workEnd",
                getString(R.string.work_end));
        EditText breakStart = ui.time(form, "breakStart", getString(R.string.break_start)), breakEnd = ui.time(form, "breakEnd",
                getString(R.string.break_end));
        EditText capacity = ui.number(form, "capacity", getString(R.string.capacity), false);
        ui.label(form, getString(R.string.clear_time_hint));

        if (existing == null) {
            start.setText("09:00");
            end.setText("17:00");
            capacity.setText("1");
        } else {
            ui.selectCode(day, existing.dayOfWeek);
            start.setText(existing.startTime);
            end.setText(existing.endTime);
            breakStart.setText(existing.breakStart);
            breakEnd.setText(existing.breakEnd);
            capacity.setText(String.valueOf(existing.capacity));
        }

        ui.dialog(existing == null ? getString(R.string.new_work_day) : getString(R.string.edit_schedule), form, getString(R.string.save),
                dialog -> {
                    LocalTime from, to, bs = null, be = null;
                    int count;
                    try {
                        from = LocalTime.parse(Ui.required(start, getString(R.string.start_required)));
                        to = LocalTime.parse(Ui.required(end, getString(R.string.end_required)));
                        count = Integer.parseInt(Ui.required(capacity, getString(R.string.capacity_required)));
                        if (!Ui.value(breakStart).isEmpty())
                            bs = LocalTime.parse(Ui.value(breakStart));
                        if (!Ui.value(breakEnd).isEmpty())
                            be = LocalTime.parse(Ui.value(breakEnd));
                    } catch (RuntimeException e) {
                        throw new IllegalArgumentException(getString(R.string.error_schedule_fields));
                    }
                    if (!from.isBefore(to) || count < 1 || (bs == null) != (be == null) ||
                            bs != null && (!bs.isBefore(be) || bs.isBefore(from) || be.isAfter(to)))
                        throw new IllegalArgumentException(getString(R.string.error_schedule_values));
                    send(existing == null ? "POST" : "PUT", existing == null ? path() : path() + "/" + existing.id,
                            ApiClient.object("dayOfWeek", ui.code(day), "startTime", from.toString(), "endTime", to.toString(),
                                    "breakStart", bs == null ? null : bs.toString(), "breakEnd", be == null ? null : be.toString(),
                                    "capacity", count), r -> {
                                dialog.dismiss();
                                load();
                            });
                });
    }
}
