package lt.veterinarija.app.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.text.InputFilter;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

import lt.veterinarija.app.BaseActivity;
import lt.veterinarija.app.R;

public final class Ui {
    private final BaseActivity activity;

    public Ui(BaseActivity activity) {
        this.activity = activity;
    }

    public int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    public LinearLayout column() {
        LinearLayout result = new LinearLayout(activity);
        result.setOrientation(LinearLayout.VERTICAL);
        result.setPadding(dp(16), dp(10), dp(16), dp(16));
        return result;
    }

    public ScrollView scroll(View content) {
        ScrollView result = new ScrollView(activity);
        result.setFillViewport(true);
        result.addView(content);
        return result;
    }

    public TextView text(String value) {
        TextView field = new TextView(activity);
        field.setText(value);
        field.setTextSize(16);
        field.setTextColor(activity.getColor(R.color.ink));
        field.setPadding(0, dp(6), 0, dp(6));
        return field;
    }

    public TextView heading(String value) {
        return text(value);
    }

    public TextView label(LinearLayout form, String value) {
        TextView field = text(value);
        form.addView(field);
        return field;
    }

    public EditText field(LinearLayout form, String key, String label, int inputType) {
        EditText field = new EditText(activity);
        field.setId(id(key));
        field.setHint(label);
        field.setContentDescription(label);
        field.setInputType(inputType);
        field.setSingleLine(true);
        field.setMinimumHeight(dp(52));
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(255)});
        form.addView(field, new LinearLayout.LayoutParams(-1, -2));
        return field;
    }

    public EditText textField(LinearLayout form, String key, String label) {
        return field(form, key, label, InputType.TYPE_CLASS_TEXT);
    }

    public EditText number(LinearLayout form, String key, String label, boolean decimal) {
        return field(form, key, label,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED | (decimal ? InputType.TYPE_NUMBER_FLAG_DECIMAL : 0));
    }

    public EditText area(LinearLayout form, String key, String label) {
        EditText field = field(form, key, label, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setSingleLine(false);
        field.setMinLines(3);
        field.setGravity(Gravity.TOP);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4000)});
        return field;
    }

    public <T> Spinner spinner(LinearLayout form, String key, String label, List<T> values) {
        label(form, label);
        Spinner spinner = new Spinner(activity);
        spinner.setId(id(key));
        spinner.setContentDescription(label);
        form.addView(spinner, new LinearLayout.LayoutParams(-1, dp(48)));
        choices(spinner, values);
        return spinner;
    }

    public <T> void choices(Spinner spinner, List<T> values) {
        ArrayAdapter<T> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    public Spinner codes(LinearLayout form, String key, String label, String[] values, boolean any) {
        List<Labels.Choice> choices = new ArrayList<>();
        if (any)
            choices.add(new Labels.Choice("", activity.getString(R.string.all)));
        for (String code : values)
            choices.add(new Labels.Choice(code, Labels.name(activity, code)));
        return spinner(form, key, label, choices);
    }

    public String code(Spinner spinner) {
        return spinner.getSelectedItem() instanceof Labels.Choice c ? c.code : "";
    }

    public void selectCode(Spinner spinner, String code) {
        for (int i = 0; i < spinner.getCount(); i++)
            if (spinner.getItemAtPosition(i) instanceof Labels.Choice c && c.code.equals(code)) {
                spinner.setSelection(i);
                return;
            }
    }

    public EditText date(LinearLayout form, String key, String label, boolean today) {
        EditText field = textField(form, key, label);
        field.setFocusable(false);
        if (today)
            field.setText(LocalDate.now().toString());
        field.setOnClickListener(v -> {
            LocalDate current;
            try {
                current = LocalDate.parse(field.getText());
            } catch (RuntimeException e) {
                current = LocalDate.now();
            }
            new DatePickerDialog(activity, (picker, y, m, d) -> field.setText(LocalDate.of(y, m + 1, d).toString()), current.getYear(),
                    current.getMonthValue() - 1, current.getDayOfMonth()).show();
        });
        field.setOnLongClickListener(v -> {
            field.setText("");
            return true;
        });
        return field;
    }

    public EditText time(LinearLayout form, String key, String label) {
        EditText field = textField(form, key, label);
        field.setFocusable(false);
        field.setOnClickListener(v -> {
            LocalTime current;
            try {
                current = LocalTime.parse(field.getText());
            } catch (RuntimeException e) {
                current = LocalTime.of(9, 0);
            }
            new TimePickerDialog(activity, (picker, h, m) -> field.setText(LocalTime.of(h, m).format(DateTimeFormatter.ofPattern("HH:mm"))),
                    current.getHour(), current.getMinute(), true).show();
        });
        field.setOnLongClickListener(v -> {
            field.setText("");
            return true;
        });
        return field;
    }

    public Button button(LinearLayout form, String label, Runnable action) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinimumHeight(dp(48));
        button.setOnClickListener(v -> activity.safe(action));
        form.addView(button, new LinearLayout.LayoutParams(-1, -2));
        return button;
    }

    public <T> ListView list(LinearLayout root, InfoAdapter<T> adapter, boolean weighted) {
        TextView empty = text(activity.getString(R.string.empty_list));
        empty.setGravity(Gravity.CENTER);
        root.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        ListView list = new ListView(activity);
        list.setDivider(null);
        list.setAdapter(adapter);
        list.setEmptyView(empty);
        root.addView(list, new LinearLayout.LayoutParams(-1, weighted ? 0 : -1, weighted ? 1 : 0));
        return list;
    }

    public void confirm(String message, Runnable action) {
        new AlertDialog.Builder(activity).setMessage(message).setNegativeButton(activity.getString(R.string.cancel),
                null).setPositiveButton(activity.getString(R.string.yes), (d, w) -> activity.safe(action)).show();
    }

    public AlertDialog dialog(String title, View form, String action, java.util.function.Consumer<AlertDialog> save) {
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(title).setView(scroll(form)).setNegativeButton(
                activity.getString(R.string.cancel), null).setPositiveButton(action, null).create();
        dialog.setOnShowListener(
                d -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> activity.safe(() -> save.accept(dialog))));
        dialog.show();
        return dialog;
    }

    public void details(String title, String value) {
        new AlertDialog.Builder(activity).setTitle(title).setMessage(value).setPositiveButton(activity.getString(R.string.close),
                null).show();
    }

    public static String value(EditText field) {
        return field.getText().toString().trim();
    }

    public static String required(EditText field, String label) {
        String value = value(field);
        if (value.isEmpty()) {
            field.setError(field.getContext().getString(R.string.required_field));
            throw new IllegalArgumentException(field.getContext().getString(R.string.fill_field, label));
        }
        return value;
    }

    private int id(String key) {
        return 0x01000000 | (key.hashCode() & 0x00ffffff);
    }
}
