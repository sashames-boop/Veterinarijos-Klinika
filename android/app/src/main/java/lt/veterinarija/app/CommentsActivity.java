package lt.veterinarija.app;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.Comment;
import lt.veterinarija.app.model.CommentThreads;
import lt.veterinarija.app.network.ApiClient;
import lt.veterinarija.app.ui.*;

public class CommentsActivity extends BaseActivity {
    private int companyId, employeeId;
    private InfoAdapter<CommentThreads.Entry> adapter;

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);
        if (isFinishing())
            return;

        companyId = getIntent().getIntExtra("companyId", 0);
        employeeId = getIntent().getIntExtra("employeeId", 0);
        screen(getString(R.string.comments_title), this::load);

        LinearLayout root = ui.column();
        ui.button(root, getString(R.string.new_comment_action), () -> editor(null, null));

        adapter = new InfoAdapter<>(this, entry -> {
            Comment c = entry.comment;
            return new InfoAdapter.Row(c.authorName, c.deleted ? getString(R.string.comment_deleted) : c.text,
                    Labels.date(c.createdAt) + (c.editedAt == null ? "" : getString(R.string.edited_suffix)) +
                            (c.parentId == null ? "" : getString(R.string.reply_context, c.parentId, entry.depth))).depth(entry.depth);
        });
        ListView list = ui.list(root, adapter, true);

        list.setOnItemClickListener((p, v, pos, id) -> safe(() -> actions(adapter.getItem(pos).comment)));
        body(root);
        load();
    }

    private String target() {
        return companyId > 0 ? "companyId=" + companyId : "employeeId=" + employeeId;
    }

    private void load() {
        get("/comments?" + target(), Comment[].class, rows -> adapter.replace(CommentThreads.flatten(Arrays.asList(rows))));
    }

    private void actions(Comment comment) {
        List<String> actions = new ArrayList<>(Arrays.asList(getString(R.string.reply), getString(R.string.view_full_text)));
        if (!comment.deleted && comment.authorId == user().id) {
            actions.add(getString(R.string.edit));
            actions.add(getString(R.string.remove));
        }

        new AlertDialog.Builder(this).setTitle(getString(R.string.comment_title, comment.id)).setItems(actions.toArray(new String[0]),
                (d, index) -> safe(() -> {
                    if (index == 0)
                        editor(comment.id, null);
                    if (index == 1)
                        ui.details(comment.authorName, comment.deleted ? getString(R.string.comment_deleted) : comment.text);
                    if (index == 2)
                        editor(null, comment);
                    if (index == 3)
                        ui.confirm(getString(R.string.delete_comment_confirmation),
                                () -> send("DELETE", "/comments/" + comment.id, null, r -> load()));
                })).show();
    }

    private void editor(Integer parentId, Comment edit) {
        LinearLayout form = ui.column();
        EditText text = ui.area(form, "commentText", getString(R.string.comment_text));
        if (edit != null)
            text.setText(edit.text);

        ui.dialog(edit == null ? getString(R.string.write_comment) : getString(R.string.edit_comment), form, getString(R.string.save),
                dialog -> {
                    com.google.gson.JsonObject body = ApiClient.object("text", Ui.required(text, getString(R.string.comment)));

                    if (edit == null) {
                        if (parentId != null)
                            body.addProperty("parentId", parentId);
                        else
                            body.addProperty(companyId > 0 ? "companyId" : "employeeId", companyId > 0 ? companyId : employeeId);
                    }

                    send(edit == null ? "POST" : "PUT", edit == null ? "/comments" : "/comments/" + edit.id, body, r -> {
                        dialog.dismiss();
                        load();
                    });
                });
    }
}
