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

    // 获取可用域名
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

    // 创建邮箱账号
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

    // 获取登录 Token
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

    // 获取邮件列表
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

    // 获取单条邮件详情（核心修改：自动剥离去除 CSS 样式、meta 标签与 HTML 代码）
    public static void getMessageDetail(String token, String messageId, ApiCallback<EmailMessage> callback) {
        new Thread(() -> {
            try {
                String response = sendRequest("GET", BASE_URL + "/messages/" + messageId, null, token);
                JSONObject item = new JSONObject(response);
                
                String id = item.optString("id");
                String from = item.has("from") ? item.getJSONObject("from").optString("address") : "未知发件人";
                String subject = item.optString("subject", "无主题");
                String intro = item.optString("intro", "");
                String createdAt = item.optString("createdAt", "");
                
                String text = item.optString("text", "");
                JSONArray htmlArr = item.optJSONArray("html");
                String htmlRaw = (htmlArr != null && htmlArr.length() > 0) ? htmlArr.getString(0) : item.optString("html", "");

                // 优先使用纯文本 text 字段；若无则深度清洗 HTML 源码
                String contentText = "";
                if (text != null && !text.trim().isEmpty()) {
                    contentText = text;
                } else if (htmlRaw != null && !htmlRaw.trim().isEmpty()) {
                    contentText = stripHtml(htmlRaw);
                } else {
                    contentText = intro;
                }
                
                EmailMessage msg = new EmailMessage(id, from, subject, contentText, createdAt);
                callback.onSuccess(msg);
            } catch (Exception e) {
                callback.onError("获取详情失败: " + e.getMessage());
            }
        }).start();
    }

    // 深度去除 HTML 中的 style 样式表、script 脚本以及所有 HTML 标签
    private static String stripHtml(String html) {
        if (html == null) return "";
        // 1. 移除 <style>...</style> 和 <script>...</script> 标签及内部代码
        String clean = html.replaceAll("(?i)<style[\\s\\S]*?>[\\s\\S]*?</style>", "");
        clean = clean.replaceAll("(?i)<script[\\s\\S]*?>[\\s\\S]*?</script>", "");
        
        // 2. 将换行类标签替换为真正的换行符
        clean = clean.replaceAll("(?i)<br\\s*/?>", "\n");
        clean = clean.replaceAll("(?i)</p>", "\n\n");
        clean = clean.replaceAll("(?i)</div>", "\n");
        
        // 3. 移除剩余所有 HTML 标签
        clean = clean.replaceAll("<[^>]+>", "");
        
        // 4. 转换常用 HTML 实体字符
        clean = clean.replace("&nbsp;", " ")
                     .replace("&amp;", "&")
                     .replace("&lt;", "<")
                     .replace("&gt;", ">")
                     .replace("&quot;", "\"");
                     
        // 5. 去除多余空行并返回
        return clean.replaceAll("\n{3,}", "\n\n").trim();
    }

    // 从服务器拉取远程配置 (版本更新 & 远程公告)
    public static void fetchAppConfig(ApiCallback<AppConfig> callback) {
        new Thread(() -> {
            try {
                String jsonUrl = "http://ftp6310801.host104.abeiyun.cn/config.json"; 
                String response = sendRequest("GET", jsonUrl, null, null);
                
                JSONObject json = new JSONObject(response);
                AppConfig config = new AppConfig();
                
                config.versionCode = json.optInt("versionCode", 1);
                config.versionName = json.optString("versionName", "1.0.0");
                config.forceUpdate = json.optBoolean("forceUpdate", false);
                config.updateUrl = json.optString("updateUrl", "");
                config.updateLog = json.optString("updateLog", "");
                
                config.showNotice = json.optBoolean("showNotice", false);
                config.noticeTitle = json.optString("noticeTitle", "");
                config.noticeContent = json.optString("noticeContent", "");

                callback.onSuccess(config);
            } catch (Exception e) {
                callback.onError("获取远程配置失败: " + e.getMessage());
            }
        }).start();
    }

    // 基础网络请求工具方法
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
