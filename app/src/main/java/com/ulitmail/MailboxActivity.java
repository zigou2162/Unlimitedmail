package com.ulitmail;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;
import java.util.List;
import java.util.UUID;

public class MailboxActivity extends AppCompatActivity {
    private DrawerLayout drawerLayout;
    private LinearLayout drawerHistoryList;
    private TextView tvEmailAddress;
    private StorageManager storage;
    private MailAccount currentAccount;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static final int MD3_SURFACE = Color.parseColor("#FEF7FF");         
    private static final int MD3_SURFACE_CONTAINER = Color.parseColor("#F3EDF7"); 
    private static final int MD3_PRIMARY = Color.parseColor("#6750A4");           
    private static final int MD3_ON_PRIMARY = Color.parseColor("#FFFFFF");      
    private static final int MD3_ON_SURFACE = Color.parseColor("#1D1B20");      
    private static final int MD3_OUTLINE = Color.parseColor("#79747E");           

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        storage = new StorageManager(this);

        drawerLayout = new DrawerLayout(this);

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(MD3_SURFACE);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(32, 48, 32, 24);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(MD3_SURFACE);

        Button btnMenu = new Button(this);
        btnMenu.setText("☰");
        btnMenu.setTextSize(20);
        btnMenu.setTextColor(MD3_PRIMARY);
        btnMenu.setBackgroundColor(Color.TRANSPARENT);
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(Gravity.START));
        topBar.addView(btnMenu);

        TextView title = new TextView(this);
        title.setText("Temp Mail");
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(MD3_ON_SURFACE);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        title.setLayoutParams(titleLp);
        title.setGravity(Gravity.CENTER);
        topBar.addView(title);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(80, 1));
        topBar.addView(spacer);
        mainLayout.addView(topBar);

        LinearLayout centerArea = new LinearLayout(this);
        centerArea.setOrientation(LinearLayout.VERTICAL);
        centerArea.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams centerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        centerArea.setLayoutParams(centerLp);
        centerArea.setPadding(48, 0, 48, 0);

        LinearLayout cardBox = new LinearLayout(this);
        cardBox.setOrientation(LinearLayout.VERTICAL);
        cardBox.setGravity(Gravity.CENTER);
        cardBox.setPadding(48, 64, 48, 64);
        
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(MD3_SURFACE_CONTAINER);
        cardBg.setCornerRadius(48);
        cardBox.setBackground(cardBg);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardBox.setLayoutParams(cardLp);

        tvEmailAddress = new TextView(this);
        tvEmailAddress.setText("正在获取邮箱...");
        tvEmailAddress.setTextSize(18);
        tvEmailAddress.setTypeface(null, Typeface.BOLD);
        tvEmailAddress.setTextColor(MD3_ON_SURFACE);
        cardBox.addView(tvEmailAddress);

        TextView tvTip = new TextView(this);
        tvTip.setText("您的临时电子邮件地址");
        tvTip.setTextSize(12);
        tvTip.setTextColor(MD3_OUTLINE);
        LinearLayout.LayoutParams tipLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tipLp.setMargins(0, 12, 0, 40);
        tvTip.setLayoutParams(tipLp);
        cardBox.addView(tvTip);

        Button btnCopy = new Button(this);
        btnCopy.setText("📋 复制电子邮件");
        btnCopy.setTextColor(MD3_ON_PRIMARY);
        
        GradientDrawable btnCopyBg = new GradientDrawable();
        btnCopyBg.setColor(MD3_PRIMARY);
        btnCopyBg.setCornerRadius(50);
        btnCopy.setBackground(btnCopyBg);

        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 120);
        btnCopy.setLayoutParams(copyLp);
        btnCopy.setOnClickListener(v -> {
            if (currentAccount != null) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("email", currentAccount.address));
                Toast.makeText(this, "邮箱已复制", Toast.LENGTH_SHORT).show();
            }
        });
        cardBox.addView(btnCopy);
        centerArea.addView(cardBox);

        Button btnChange = new Button(this);
        btnChange.setText("🔄 更改 / 生成新邮箱");
        btnChange.setBackgroundColor(Color.TRANSPARENT);
        btnChange.setTextColor(MD3_PRIMARY);
        LinearLayout.LayoutParams changeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        changeLp.topMargin = 32;
        btnChange.setLayoutParams(changeLp);
        btnChange.setOnClickListener(v -> generateNewMail());
        centerArea.addView(btnChange);

        mainLayout.addView(centerArea);

        LinearLayout bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setBackgroundColor(MD3_SURFACE_CONTAINER);
        bottomNav.setPadding(16, 16, 16, 16);

        Button btnNavEmail = new Button(this);
        btnNavEmail.setText("✉ 电子邮件");
        btnNavEmail.setTextColor(MD3_PRIMARY);
        btnNavEmail.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        btnNavEmail.setLayoutParams(navLp);

        Button btnNavInbox = new Button(this);
        btnNavInbox.setText("📥 收件箱");
        btnNavInbox.setTextColor(MD3_OUTLINE);
        btnNavInbox.setBackgroundColor(Color.TRANSPARENT);
        btnNavInbox.setLayoutParams(navLp);
        btnNavInbox.setOnClickListener(v -> {
            if (currentAccount != null) {
                Intent intent = new Intent(this, EmailActivity.class);
                intent.putExtra("account", currentAccount);
                startActivity(intent);
            } else {
                Toast.makeText(this, "请先生成邮箱", Toast.LENGTH_SHORT).show();
            }
        });

        bottomNav.addView(btnNavEmail);
        bottomNav.addView(btnNavInbox);
        mainLayout.addView(bottomNav);

        drawerLayout.addView(mainLayout);

        LinearLayout drawerContent = new LinearLayout(this);
        drawerContent.setOrientation(LinearLayout.VERTICAL);
        drawerContent.setBackgroundColor(MD3_SURFACE);
        DrawerLayout.LayoutParams drawerLp = new DrawerLayout.LayoutParams(
                750, DrawerLayout.LayoutParams.MATCH_PARENT);
        drawerLp.gravity = Gravity.START;
        drawerContent.setLayoutParams(drawerLp);
        drawerContent.setPadding(32, 64, 32, 32);

        TextView drawerHeader = new TextView(this);
        drawerHeader.setText("过往邮箱历史");
        drawerHeader.setTextSize(18);
        drawerHeader.setTypeface(null, Typeface.BOLD);
        drawerHeader.setTextColor(MD3_ON_SURFACE);
        drawerContent.addView(drawerHeader);

        ScrollView drawerScroll = new ScrollView(this);
        drawerHistoryList = new LinearLayout(this);
        drawerHistoryList.setOrientation(LinearLayout.VERTICAL);
        drawerScroll.addView(drawerHistoryList);
        drawerContent.addView(drawerScroll);

        drawerLayout.addView(drawerContent);

        setContentView(drawerLayout);

        List<MailAccount> accounts = storage.getAccounts();
        if (!accounts.isEmpty()) {
            currentAccount = accounts.get(0);
            tvEmailAddress.setText(currentAccount.address);
        } else {
            generateNewMail();
        }
        refreshDrawerHistory();

        // 启动时检查更新与远程公告
        checkRemoteConfig();
    }

    private void checkRemoteConfig() {
        MailApi.fetchAppConfig(new MailApi.ApiCallback<AppConfig>() {
            @Override
            public void onSuccess(AppConfig config) {
                mainHandler.post(() -> {
                    int localVersionCode = getLocalVersionCode();

                    if (config.versionCode > localVersionCode) {
                        AlertDialog.Builder builder = new AlertDialog.Builder(MailboxActivity.this)
                                .setTitle("发现新版本 v" + config.versionName)
                                .setMessage(config.updateLog)
                                .setPositiveButton("立即更新", (dialog, which) -> {
                                    if (config.updateUrl != null && !config.updateUrl.isEmpty()) {
                                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(config.updateUrl));
                                        startActivity(intent);
                                    }
                                });

                        if (config.forceUpdate) {
                            builder.setCancelable(false);
                        } else {
                            builder.setNegativeButton("稍后再说", null);
                        }
                        builder.show();
                    } else if (config.showNotice) {
                        new AlertDialog.Builder(MailboxActivity.this)
                                .setTitle(config.noticeTitle)
                                .setMessage(config.noticeContent)
                                .setPositiveButton("我知道了", null)
                                .show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                // 网络失败时忽略，保障离线/弱网体验
            }
        });
    }

    private int getLocalVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 1;
        }
    }

    private void generateNewMail() {
        tvEmailAddress.setText("正在生成新邮箱...");
        MailApi.getDomain(new MailApi.ApiCallback<String>() {
            @Override
            public void onSuccess(String domain) {
                String prefix = "user_" + UUID.randomUUID().toString().substring(0, 8);
                String email = prefix + "@" + domain;
                String pwd = "Pass_" + System.currentTimeMillis();

                MailApi.createAccount(email, pwd, new MailApi.ApiCallback<MailAccount>() {
                    @Override
                    public void onSuccess(MailAccount account) {
                        mainHandler.post(() -> {
                            currentAccount = account;
                            tvEmailAddress.setText(account.address);

                            List<MailAccount> list = storage.getAccounts();
                            list.add(0, account);
                            storage.saveAccounts(list);

                            refreshDrawerHistory();
                            Toast.makeText(MailboxActivity.this, "生成成功", Toast.LENGTH_SHORT).show();
                        });
                    }
                    @Override public void onError(String error) { showError(error); }
                });
            }
            @Override public void onError(String error) { showError(error); }
        });
    }

    private void refreshDrawerHistory() {
        drawerHistoryList.removeAllViews();
        List<MailAccount> list = storage.getAccounts();
        for (MailAccount acc : list) {
            TextView item = new TextView(this);
            item.setText(acc.address);
            item.setTextSize(14);
            item.setTextColor(MD3_ON_SURFACE);
            item.setPadding(24, 32, 24, 32);
            item.setOnClickListener(v -> {
                currentAccount = acc;
                tvEmailAddress.setText(acc.address);
                drawerLayout.closeDrawer(Gravity.START);
                Toast.makeText(this, "已切换邮箱", Toast.LENGTH_SHORT).show();
            });
            drawerHistoryList.addView(item);
        }
    }

    private void showError(String error) {
        mainHandler.post(() -> Toast.makeText(this, "错误: " + error, Toast.LENGTH_LONG).show());
    }
}
