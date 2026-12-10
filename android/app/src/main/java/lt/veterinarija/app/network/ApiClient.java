package lt.veterinarija.app.network;

import com.google.gson.*;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ApiClient {
    // Kurejo nustatomas adresas. Naudotojai jo programeles languose nekeicia.
    public static final String BASE_URL = "http://10.0.2.2:8080/api";
    public static final Gson GSON = new Gson();
    private final SessionStore session;

    public ApiClient(SessionStore session) {
        this.session = session;
    }

    public static class ApiException extends IOException {
        public final int status;

        public ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    public static String normalizeBaseUrl(String value) {
        String result = value.trim().replaceAll("/+$", "");

        try {
            URI uri = URI.create(result);
            if (!Arrays.asList("http", "https").contains(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null ||
                    uri.getQuery() != null || uri.getFragment() != null)
                throw new IllegalArgumentException();
            if (!result.endsWith("/api"))
                result += "/api";
            return result;

        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Enter a server address, e.g. http://10.0.2.2:8080/api");
        }
    }

    public static JsonObject object(Object... pairs) {
        JsonObject object = new JsonObject();
        for (int i = 0; i < pairs.length; i += 2)
            object.add(pairs[i].toString(), GSON.toJsonTree(pairs[i + 1]));
        return object;
    }

    public static String query(Map<String, String> values) {
        StringJoiner result = new StringJoiner("&");

        for (var entry : values.entrySet())
            if (entry.getValue() != null && !entry.getValue().trim().isEmpty())
                result.add(encode(entry.getKey()) + "=" + encode(entry.getValue()));

        return result.length() == 0 ? "" : "?" + result;
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }

    public <T> T get(String path, Class<T> type) throws IOException {
        return GSON.fromJson(request("GET", path, null), type);
    }

    public String request(String method, String path, Object body) throws IOException {
        int generation = session.generation();
        HttpURLConnection connection = open(method, path);

        try {
            if (body != null) {
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                connection.setDoOutput(true);

                byte[] bytes = GSON.toJson(body).getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(bytes);
                }
            }
            check(connection, generation);
            return new String(read(connection.getInputStream(), 8 * 1024 * 1024), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    public byte[] photo(int id) throws IOException {
        int generation = session.generation();
        HttpURLConnection connection = open("GET", "/photos/" + id);

        try {
            check(connection, generation);
            return read(connection.getInputStream(), 6 * 1024 * 1024);
        } finally {
            connection.disconnect();
        }
    }

    public String upload(int registrationId, byte[] jpeg) throws IOException {
        if (jpeg.length == 0 || jpeg.length > 5 * 1024 * 1024)
            throw new IllegalArgumentException("Choose a JPEG photo up to 5 MB.");
        int generation = session.generation();
        String boundary = "VetPhoto" + UUID.randomUUID().toString().replace("-", "");
        HttpURLConnection connection = open("POST", "/registrations/" + registrationId + "/photos");
        try {
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            connection.setDoOutput(true);
            byte[] head = ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"pet.jpg\"\r\n" +
                    "Content-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8);
            byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(head.length + jpeg.length + tail.length);

            try (OutputStream out = connection.getOutputStream()) {
                out.write(head);
                out.write(jpeg);
                out.write(tail);
            }
            check(connection, generation);
            return new String(read(connection.getInputStream(), 1024 * 1024), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    private HttpURLConnection open(String method, String path) throws IOException {
        if (!path.startsWith("/") || path.startsWith("//"))
            throw new IllegalArgumentException("Invalid API path.");
        HttpURLConnection connection = (HttpURLConnection) new URL(normalizeBaseUrl(session.getBaseUrl()) + path).openConnection();

        connection.setRequestMethod(method);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(20000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Accept-Language", "en");

        String cookie = session.getCookie();
        if (!cookie.trim().isEmpty())
            connection.setRequestProperty("Cookie", cookie);
        return connection;
    }

    private void check(HttpURLConnection connection, int generation) throws IOException {
        int status = connection.getResponseCode();
        if (session.generation() != generation)
            throw new ApiException(401, "The session changed. Please sign in again.");
        for (var header : connection.getHeaderFields().entrySet())
            if ("Set-Cookie".equalsIgnoreCase(header.getKey())) {
                for (String value : header.getValue())
                    for (HttpCookie cookie : HttpCookie.parse(value))
                        if ("JSESSIONID".equals(cookie.getName()))
                            session.saveCookie(cookie.hasExpired() ? "" : "JSESSIONID=" + cookie.getValue(), generation);
            }
        if (status >= 200 && status < 300)
            return;
        String message = "Server error (" + status + ").";

        try {
            String body = new String(read(connection.getErrorStream(), 1024 * 1024), StandardCharsets.UTF_8);
            JsonObject error = GSON.fromJson(body, JsonObject.class);
            for (String key : Arrays.asList("error", "detail", "message"))
                if (error != null && error.has(key) && error.get(key).isJsonPrimitive()) {
                    message = error.get(key).getAsString();
                    break;
                }
        } catch (RuntimeException ignored) {
        }
        if (status == 401)
            session.clearSession();
        throw new ApiException(status, message);
    }

    private static byte[] read(InputStream input, int limit) throws IOException {
        if (input == null)
            return new byte[0];

        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;

            while ((count = in.read(buffer)) != -1) {
                if (out.size() + count > limit)
                    throw new IOException("The server response is too large.");
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        }
    }
}
