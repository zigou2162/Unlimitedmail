package com.ulitmail;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MailApi {
    private static final String BASE_URL = "https://api.mail.tm";

    public interface ApiCallback<T> {
        void onSuccess(T result);
        void onError(String error);
    }

    public static void getDomain(ApiCallback<String> callback) {
        new Thread(() -> {
            try {
                String response = sendRequest("GET", BASE_URL + "/domains", null, null);
                JSONArray members;
                if (response.trim().startsWith("[")) {
                    members = new JSONArray(response);
                } else {
                    JSONObject json = new JSONObject(response);
                    members = json.getJSONArray("hydra:member");
                }
                
                if (members.length() > 0) {
                    callback.onSuccess(members.getJSONObject(0).getString("domain"));
                } else {
                    callback.onError("未找到可用域名");
                }
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public static void createAccount(String address, String password, ApiCallback<MailAccount> callback) {
        new Thread(() -> {
            try {
                JSONObject bodyJson = new JSONObject();
                bodyJson.put("address", address);
                bodyJson.put("password", password);

                String response = sendRequest("POST", BASE_URL + "/accounts", bodyJson.toString(), null);
                JSONObject respJson = new JSONObject(response);
                String id = respJson.optString("id");

                getToken(address, password, new ApiCallback<String>() {
                    @Override
                    public void onSuccess(String token) {
                        callback.onSuccess(new MailAccount(id, address, password, token));
                    }
                    @Override
                    public void onError(String error) {
                        callback.onError(error);
                    }
                });
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public static void getToken(String address, String password, ApiCallback<String> callback) {
        new Thread(() -> {
            try {
                JSONObject bodyJson = new JSONObject();
                bodyJson.put("address", address);
                bodyJson.put("password", password);

                String response = sendRequest("POST", BASE_URL + "/token", bodyJson.toString(), null);
                JSONObject respJson = new JSONObject(response);
                callback.onSuccess(respJson.getString("token"));
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public static void fetchMessages(String token, ApiCallback<List<EmailMessage>> callback) {
        new Thread(() -> {
            try {
                String response = sendRequest("GET", BASE_URL + "/messages", null, token);
                List<EmailMessage> list = new ArrayList<>();
                
                String trimmed = response.trim();
                JSONArray members;
                if (trimmed.startsWith("[")) {
                    members = new JSONArray(trimmed);
                } else if (trimmed.startsWith("{")) {
                    JSONObject json = new JSONObject(trimmed);
                    if (json.has("hydra:member")) {
                        members = json.getJSONArray("hydra:member");
                    } else {
                        members = new JSONArray();
                    }
                } else {
                    members = new JSONArray();
                }

                for (int i = 0; i < members.length(); i++) {
                    JSONObject item = members.getJSONObject(i);
                    String id = item.optString("id");
                    String from = item.has("from") ? item.getJSONObject("from").optString("address") : "未知发件人";
                    String subject = item.optString("subject", "无主题");
                    String intro = item.optString("intro", "");
                    String createdAt = item.optString("createdAt", "");
                    list.add(new EmailMessage(id, from, subject, intro, createdAt));
                }
                callback.onSuccess(list);
            } catch (Exception e) {
                callback.onError("解析邮件失败: " + e.getMessage());
            }
        }).start();
    }

    private static String sendRequest(String method, String urlStr, String jsonBody, String token) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);

        if (token != null) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        if (jsonBody != null) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }
        }

        int code = conn.getResponseCode();
        BufferedReader br = new BufferedReader(new InputStreamReader(
                code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream(),
                StandardCharsets.UTF_8));

        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line.trim());
        }
        return sb.toString();
    }
}
