package lt.veterinarija.app.ui;

import android.content.Context;
import android.view.*;
import android.widget.*;

import java.util.*;

import lt.veterinarija.app.R;

public class InfoAdapter<T> extends ArrayAdapter<T> {
    public interface Renderer<T> {
        Row row(T value);
    }

    public static class Row {
        public final String title, body, meta;
        public boolean unread;
        public int depth;

        public Row(String title, String body, String meta) {
            this.title = title;
            this.body = body;
            this.meta = meta;
        }

        public Row unread(boolean value) {
            unread = value;
            return this;
        }

        public Row depth(int value) {
            depth = value;
            return this;
        }
    }

    private final Renderer<T> renderer;

    public InfoAdapter(Context context, Renderer<T> renderer) {
        super(context, R.layout.item_info, new ArrayList<>());
        this.renderer = renderer;
    }

    public void replace(T[] values) {
        clear();
        if (values != null)
            addAll(values);
        notifyDataSetChanged();
    }

    public void replace(List<T> values) {
        clear();
        addAll(values);
        notifyDataSetChanged();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView == null ? LayoutInflater.from(getContext()).inflate(R.layout.item_info, parent, false) : convertView;
        Row row = renderer.row(getItem(position));

        ((TextView) view.findViewById(R.id.itemTitle)).setText(row.title);
        optional(view.findViewById(R.id.itemBody), row.body);
        optional(view.findViewById(R.id.itemMeta), row.meta);
        view.findViewById(R.id.itemCard).setBackgroundResource(row.unread ? R.drawable.bg_unread : R.drawable.bg_card);

        int indent = (int) ((12 + Math.min(row.depth, 6) * 12) * getContext().getResources().getDisplayMetrics().density);
        view.setPadding(indent, view.getPaddingTop(), view.getPaddingRight(), view.getPaddingBottom());
        return view;
    }

    private void optional(TextView field, String value) {
        field.setText(value);
        field.setVisibility(value == null || value.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
