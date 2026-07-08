package com.navkunj.ishqify;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.UnknownHostException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

public final class CloudinaryUploader {

    public interface Callback {
        void onSuccess(String secureUrl);
        void onError(String message);
    }

    private static final String CLOUDINARY_CLOUD_NAME = "dudu9fqyr";
    private static final String CLOUDINARY_UPLOAD_PRESET = "soulsync_unsigned";
    private static final String CLOUDINARY_UPLOAD_HOST = "https://api.cloudinary.com";
    private static final int CONNECT_TIMEOUT_MS = 20000;
    private static final int READ_TIMEOUT_MS = 45000;
    private static final int MAX_ATTEMPTS = 3;

    private CloudinaryUploader() {
    }

    public static void uploadImage(Context context, Uri uri, String folder, Callback callback) {
        Context appContext = context.getApplicationContext();
        if (!hasInternet(appContext)) {
            callback.onError("No active internet connection. Please turn on Wi-Fi/mobile data and try again.");
            return;
        }
        new Thread(() -> {
            Exception lastError = null;
            for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                try {
                    callback.onSuccess(uploadImageOnce(appContext, uri, folder));
                    return;
                } catch (UnknownHostException error) {
                    lastError = error;
                    sleepBeforeRetry(attempt);
                } catch (Exception error) {
                    callback.onError(error.getMessage() == null ? "Upload failed" : error.getMessage());
                    return;
                }
            }
            callback.onError("Unable to reach Cloudinary. Check DNS/internet on this device and try again. (" + lastError.getMessage() + ")");
        }).start();
    }

    private static String uploadImageOnce(Context appContext, Uri uri, String folder) throws Exception {
                String boundary = "SoulSyncBoundary" + UUID.randomUUID();
                URL url = new URL(String.format(Locale.US,
                        CLOUDINARY_UPLOAD_HOST + "/v1_1/%s/image/upload",
                        CLOUDINARY_CLOUD_NAME));
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoOutput(true);
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

                try (OutputStream outputStream = connection.getOutputStream()) {
                    writeFormField(outputStream, boundary, "upload_preset", CLOUDINARY_UPLOAD_PRESET);
                    writeFormField(outputStream, boundary, "folder", folder);
                    writeFileField(appContext, outputStream, boundary, uri);
                    outputStream.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
                }

                int responseCode = connection.getResponseCode();
                InputStream responseStream = responseCode >= 200 && responseCode < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                String response = readFully(responseStream);
                if (responseCode < 200 || responseCode >= 300) {
                    throw new IllegalStateException("Cloudinary upload failed: " + response);
                }

                String secureUrl = extractJsonString(response, "secure_url");
                if (secureUrl == null || secureUrl.isEmpty()) {
                    throw new IllegalStateException("Cloudinary URL missing");
                }
                return secureUrl;
    }

    private static boolean hasInternet(Context context) {
        ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) return true;
        Network network = manager.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private static void sleepBeforeRetry(int attempt) {
        if (attempt >= MAX_ATTEMPTS) return;
        try {
            Thread.sleep(900L * attempt);
        } catch (InterruptedException ignored) {
        }
    }

    private static void writeFormField(OutputStream outputStream, String boundary, String name, String value) throws Exception {
        outputStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write((value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }

    private static void writeFileField(Context context, OutputStream outputStream, String boundary, Uri uri) throws Exception {
        outputStream.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.write("Content-Disposition: form-data; name=\"file\"; filename=\"soulsync_profile\"\r\n".getBytes(StandardCharsets.UTF_8));
        outputStream.write("Content-Type: image/*\r\n\r\n".getBytes(StandardCharsets.UTF_8));
        try (InputStream inputStream = openUploadStream(context, uri)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        }
        outputStream.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private static InputStream openUploadStream(Context context, Uri uri) throws Exception {
        if ("file".equals(uri.getScheme())) return new FileInputStream(new File(uri.getPath()));
        InputStream inputStream = context.getContentResolver().openInputStream(uri);
        if (inputStream == null) throw new IllegalStateException("Cannot open selected image");
        return inputStream;
    }

    private static String readFully(InputStream inputStream) throws Exception {
        if (inputStream == null) return "";
        byte[] buffer = new byte[8192];
        StringBuilder builder = new StringBuilder();
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            builder.append(new String(buffer, 0, bytesRead, StandardCharsets.UTF_8));
        }
        return builder.toString();
    }

    private static String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start == -1) return null;
        start += marker.length();
        int end = json.indexOf('"', start);
        if (end == -1) return null;
        return json.substring(start, end).replace("\\/", "/");
    }
}
