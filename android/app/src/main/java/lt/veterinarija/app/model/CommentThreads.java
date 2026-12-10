package lt.veterinarija.app.model;

import java.util.*;

import lt.veterinarija.app.model.ApiModels.Comment;

public final class CommentThreads {
    private CommentThreads() {
    }

    public static class Entry {
        public final Comment comment;
        public final int depth;

        public Entry(Comment comment, int depth) {
            this.comment = comment;
            this.depth = depth;
        }
    }

    public static List<Entry> flatten(List<Comment> comments) {

        Map<Integer, Comment> byId = new LinkedHashMap<>();
        for (Comment c : comments)
            byId.put(c.id, c);
        Map<Integer, List<Comment>> children = new LinkedHashMap<>();
        List<Comment> roots = new ArrayList<>();

        for (Comment c : comments) {
            if (c.parentId == null || !byId.containsKey(c.parentId))
                roots.add(c);
            else
                children.computeIfAbsent(c.parentId, k -> new ArrayList<>()).add(c);
        }

        List<Entry> result = new ArrayList<>();
        Set<Integer> visited = new HashSet<>();
        List<Comment> starts = new ArrayList<>(roots);
        starts.addAll(comments);

        for (Comment start : starts) {
            if (visited.contains(start.id))
                continue;

            Deque<Entry> stack = new ArrayDeque<>();
            stack.push(new Entry(start, 0));
            while (!stack.isEmpty()) {
                Entry entry = stack.pop();
                if (!visited.add(entry.comment.id))
                    continue;
                result.add(entry);
                List<Comment> replies = children.getOrDefault(entry.comment.id, Collections.emptyList());

                for (int i = replies.size() - 1; i >= 0; i--)
                    stack.push(new Entry(replies.get(i), entry.depth + 1));
            }
        }
        return result;
    }
}
