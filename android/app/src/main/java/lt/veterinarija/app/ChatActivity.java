package lt.veterinarija.app;

import android.os.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.Message;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class ChatActivity extends BaseActivity {
    private int registrationId;
    private InfoAdapter<Message> adapter;
    private EditText draft;
    private ListView list;
    private boolean visible;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());

    private final Runnable poll = new Runnable() {
        public void run() {
            if (visible) {
                if (!busy())
                    load(true);
                pollHandler.postDelayed(this, 10000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);
        if (isFinishing())
            return;

        registrationId = getIntent().getIntExtra("registrationId", 0);
        screen(getString(R.string.chat_title), () -> load(false));

        LinearLayout root = ui.column();
        adapter = new InfoAdapter<>(this, m -> new InfoAdapter.Row((m.unread ? getString(R.string.new_message_prefix) : "") + m.senderName,
                m.deleted ? getString(R.string.message_deleted) : m.text,
                Labels.date(m.sentAt) + (m.editedAt == null ? "" : getString(R.string.edited_suffix)) + "\n" + receipt(m)).unread(
                m.unread));

        list = ui.list(root, adapter, true);
        list.setOnItemClickListener((p, v, position, id) -> safe(() -> actions(adapter.getItem(position))));

        draft = ui.area(root, "chatDraft", getString(R.string.your_message));
        draft.setMinLines(2);
        draft.setMaxLines(4);

        ui.button(root, getString(R.string.send), () -> {
            String value = Ui.required(draft, getString(R.string.message));
            send("POST", messages(), ApiClient.object("text", value), r -> {
                draft.setText("");
                load(false);
            });
        });
        body(root);
    }

    private String messages() {
        return "/registrations/" + registrationId + "/messages";
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        if (adapter != null)
            load(false);
        pollHandler.postDelayed(poll, 10000);
    }

    @Override
    protected void onPause() {
        visible = false;
        pollHandler.removeCallbacks(poll);
        super.onPause();
    }

    private void load(boolean quiet) {
        request(() -> api.get(messages(), Message[].class), values -> {
            if (!visible)
                return;

            int first = list.getFirstVisiblePosition();
            boolean atBottom = adapter.getCount() == 0 || list.getLastVisiblePosition() >= adapter.getCount() - 2;

            adapter.replace(values);
            list.setSelection(atBottom ? Math.max(0, values.length - 1) : first);

            boolean unread = false;
            for (Message value : values)
                if (value.unread)
                    unread = true;

            if (unread)
                request(() -> api.request("POST", messages() + "/read", null), r -> {
                }, true);
        }, quiet);
    }

    private String receipt(Message m) {
        if (m.deleted)
            return "";
        if (m.senderId != user().id)
            return m.unread ? getString(R.string.unread) : getString(R.string.read_at, Labels.date(m.readAt));

        int readers = 0;
        String last = "";

        if (m.readAtByUser != null)
            for (var entry : m.readAtByUser.entrySet())
                if (!entry.getKey().equals(String.valueOf(user().id)) && entry.getValue() != null) {
                    readers++;
                    if (entry.getValue().compareTo(last) > 0)
                        last = entry.getValue();
                }
        return readers == 0 ? getString(R.string.not_read_yet) : getString(R.string.read_by, readers, Labels.date(last));
    }

    private void actions(Message message) {
        if (message.deleted)
            return;
        List<String> options = new ArrayList<>();
        options.add(getString(R.string.view_message));

        if (message.senderId == user().id) {
            options.add(getString(R.string.edit));
            options.add(getString(R.string.remove));
        }

        new AlertDialog.Builder(this).setTitle(message.senderName).setItems(options.toArray(new String[0]), (dialog, index) -> safe(() -> {
            if (index == 0)
                ui.details(message.senderName, message.text);

            if (index == 1) {
                LinearLayout form = ui.column();
                EditText text = ui.area(form, "editMessage", getString(R.string.message_label));
                text.setText(message.text);

                ui.dialog(getString(R.string.edit_message), form, getString(R.string.save), editor -> send("PUT", "/messages/" + message.id,
                        ApiClient.object("text", Ui.required(text, getString(R.string.message))), r -> {
                            editor.dismiss();
                            load(false);
                        }));
            }
            if (index == 2)
                ui.confirm(getString(R.string.delete_message_confirmation),
                        () -> send("DELETE", "/messages/" + message.id, null, r -> load(false)));
        })).show();
    }
}
