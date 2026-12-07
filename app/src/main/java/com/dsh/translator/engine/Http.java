package com.dsh.translator.engine;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPInputStream;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** 极简 HTTP 工具：不引第三方库，够两个翻译引擎用。 */
public final class Http {
    public static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36";

    static {
        CookieHandler.setDefault(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    }

    private Http() {
    }

    public static class Response {
        public final int code;
        public final String body;

        Response(int code, String body) {
            this.code = code;
            this.body = body;
        }

        public boolean ok() {
            return code >= 200 && code < 300;
        }
    }

    public static Response get(String url, Map<String, String> headers) throws IOException {
        HttpURLConnection connection = open(url, "GET", headers);
        return read(connection);
    }

    public static Response postForm(String url, Map<String, String> headers, Map<String, String> form)
            throws IOException {
        HttpURLConnection connection = open(url, "POST", headers);
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
        StringBuilder body = new StringBuilder();
        for (Map.Entry<String, String> entry : form.entrySet()) {
            if (body.length() > 0) body.append('&');
            body.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
            body.append('=');
            body.append(URLEncoder.encode(entry.getValue(), "UTF-8"));
        }
        write(connection, body.toString().getBytes(StandardCharsets.UTF_8));
        return read(connection);
    }

    public static Response postJson(String url, Map<String, String> headers, String json) throws IOException {
        HttpURLConnection connection = open(url, "POST", headers);
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        write(connection, json.getBytes(StandardCharsets.UTF_8));
        return read(connection);
    }

    private static HttpURLConnection open(String url, String method, Map<String, String> headers)
            throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(60000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", UA);
        connection.setRequestProperty("Accept-Encoding", "gzip");
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                connection.setRequestProperty(entry.getKey(), entry.getValue());
            }
        }
        return connection;
    }

    private static void write(HttpURLConnection connection, byte[] data) throws IOException {
        connection.setDoOutput(true);
        connection.setFixedLengthStreamingMode(data.length);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(data);
        }
    }

    private static Response read(HttpURLConnection connection) throws IOException {
        int code = connection.getResponseCode();
        InputStream in = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
        if (in != null && "gzip".equalsIgnoreCase(connection.getContentEncoding())) {
            in = new GZIPInputStream(in);
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        if (in != null) {
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) > 0) {
                buffer.write(chunk, 0, read);
            }
            in.close();
        }
        connection.disconnect();
        return new Response(code, new String(buffer.toByteArray(), StandardCharsets.UTF_8));
    }
}
