package com.ulitmail;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class StorageManager {
    private static final String PREF_NAME = "ulitmail_prefs";
    private static final String KEY_ACCOUNTS = "accounts";
    private final SharedPreferences prefs;

    public StorageManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveAccounts(List<MailAccount> accounts) {
        JSONArray array = new JSONArray();
        for (MailAccount acc : accounts) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", acc.id);
                obj.put("address", acc.address);
                obj.put("password", acc.password);
                obj.put("token", acc.token);
                array.put(obj);
            } catch (Exception ignored) {}
        }
        prefs.edit().putString(KEY_ACCOUNTS, array.toString()).apply();
    }

    public List<MailAccount> getAccounts() {
        List<MailAccount> list = new ArrayList<>();
        String json = prefs.getString(KEY_ACCOUNTS, null);
        if (json == null) return list;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                list.add(new MailAccount(
                        obj.optString("id"),
                        obj.optString("address"),
                        obj.optString("password"),
                        obj.optString("token")
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void saveMessages(String accountAddress, List<EmailMessage> messages) {
        JSONArray array = new JSONArray();
        for (EmailMessage msg : messages) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", msg.id);
                obj.put("fromAddress", msg.fromAddress);
                obj.put("subject", msg.subject);
                obj.put("intro", msg.intro);
                obj.put("createdAt", msg.createdAt);
                array.put(obj);
            } catch (Exception ignored) {}
        }
        prefs.edit().putString("msg_" + accountAddress, array.toString()).apply();
    }

    public List<EmailMessage> getMessages(String accountAddress) {
        List<EmailMessage> list = new ArrayList<>();
        String json = prefs.getString("msg_" + accountAddress, null);
        if (json == null) return list;
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                list.add(new EmailMessage(
                        obj.optString("id"),
                        obj.optString("fromAddress"),
                        obj.optString("subject"),
                        obj.optString("intro"),
                        obj.optString("createdAt")
                ));
            }
        } catch (Exception ignored) {}
        return list;
    }
}
