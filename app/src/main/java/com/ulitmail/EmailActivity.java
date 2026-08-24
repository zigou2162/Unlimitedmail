package com.ulitmail;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class EmailActivity extends AppCompatActivity {
    private LinearLayout msgContainer;
    private MailAccount activeAccount;
    private StorageManager storage;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    // MD3 常用色彩定义
    private static final int MD3_SURFACE = Color.parseColor("#FEF7FF");      // 表面背景色
    private static final int MD3_SURFACE_CONTAINER = Color.parseColor("#F3EDF7"); // 卡片容器色
    private static final int MD3_PRIMARY = Color.parseColor("#6750A4");        // 主题紫
    private static final int MD3_ON_SURFACE = Color.parseColor("#1D1B20");     // 文本深色
    private static final int MD3_OUTLINE = Color.parseColor("#79747E");        // 辅助灰色

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        storage = new StorageManager(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activeAccount = getIntent().getSerializableExtra("account", MailAccount.class);
        } else {
            activeAccount = (MailAccount) getIntent().getSerializableExtra("account");
        }

        // 根布局（MD3 Surface 背景）
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(MD3_SURFACE);

        // 1. MD3 顶部 TopBar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(32, 48, 32, 24);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(MD3_SURFACE);

        Button btnBack = new Button(this);
        btnBack.setText("← 返回");
        btnBack.setTextColor(MD3_PRIMARY);
        btnBack.setBackgroundColor(Color.TRANSPARENT);
        btnBack.setOnClickListener(v -> finish());
        topBar.addView(btnBack);

        TextView title = new TextView(this);
        title.setText("收件箱");
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(MD3_ON_SURFACE);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        title.setLayoutParams(titleLp);
        title.setGravity(Gravity.CENTER);
        topBar.addView(title);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(120, 1));
        topBar.addView(spacer);
        root.addView(topBar);

        // 2. MD3 风格的胶丸形状刷新按钮 (Outlined Button)
        Button btnRefresh = new Button(this);
        btnRefresh.setText("🔄 刷新收件箱");
        btnRefresh.setTextColor(MD3_PRIMARY);
        
        GradientDrawable refreshBg = new GradientDrawable();
        refreshBg.setColor(Color.TRANSPARENT);
        refreshBg.setCornerRadius(50); // 大圆角胶丸
        refreshBg.setStroke(3, MD3_PRIMARY);
        btnRefresh.setBackground(refreshBg);

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 120);
        btnLp.setMargins(48, 16, 48, 24);
        btnRefresh.setLayoutParams(btnLp);
        btnRefresh.setOnClickListener(v -> loadEmails());
        root.addView(btnRefresh);

        // 3. 邮件列表滚动区
        ScrollView scrollView = new ScrollView(this);
        msgContainer = new LinearLayout(this);
        msgContainer.setOrientation(LinearLayout.VERTICAL);
        msgContainer.setPadding(48, 16, 48, 48);
        scrollView.addView(msgContainer);
        root.addView(scrollView);

        setContentView(root);

        if (activeAccount != null) {
            renderMessages(storage.getMessages(activeAccount.address));
            loadEmails();
        }
    }

    private void loadEmails() {
        if (activeAccount == null) return;
        if (activeAccount.token == null || activeAccount.token.isEmpty()) {
            MailApi.getToken(activeAccount.address, activeAccount.password, new MailApi.ApiCallback<String>() {
                @Override
                public void onSuccess(String token) {
                    activeAccount.token = token;
                    fetchRemote();
                }
                @Override public void onError(String error) { showError(error); }
            });
        } else {
            fetchRemote();
        }
    }

    private void fetchRemote() {
        MailApi.fetchMessages(activeAccount.token, new MailApi.ApiCallback<List<EmailMessage>>() {
            @Override
            public void onSuccess(List<EmailMessage> result) {
                mainHandler.post(() -> {
                    storage.saveMessages(activeAccount.address, result);
                    renderMessages(result);
                    Toast.makeText(EmailActivity.this, "收件箱同步成功", Toast.LENGTH_SHORT).show();
                });
            }
            @Override
            public void onError(String error) {
                mainHandler.post(() -> Toast.makeText(EmailActivity.this, error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void renderMessages(List<EmailMessage> messages) {
        msgContainer.removeAllViews();
        if (messages == null || messages.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("暂无收到邮件\n(验证码发送后请点击上方刷新按钮)");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, 150, 0, 0);
            empty.setTextColor(MD3_OUTLINE);
            empty.setTextSize(14);
            msgContainer.addView(empty);
            return;
        }

        for (EmailMessage msg : messages) {
            // MD3 卡片容器 (Elevated Card 样式，圆角 24dp)
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(MD3_SURFACE_CONTAINER);
            cardBg.setCornerRadius(48); // 大圆角
            card.setBackground(cardBg);
            card.setPadding(40, 40, 40, 40);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 24);
            card.setLayoutParams(lp);

            TextView from = new TextView(this);
            from.setText("发件人: " + msg.fromAddress);
            from.setTextSize(12);
            from.setTextColor(MD3_OUTLINE);

            TextView subject = new TextView(this);
            subject.setText(msg.subject);
            subject.setTextSize(16);
            subject.setTypeface(null, Typeface.BOLD);
            subject.setTextColor(MD3_ON_SURFACE);
            subject.setPadding(0, 12, 0, 12);

            TextView intro = new TextView(this);
            intro.setText(msg.intro);
            intro.setTextSize(14);
            intro.setTextColor(MD3_ON_SURFACE);

            card.addView(from);
            card.addView(subject);
            card.addView(intro);

            msgContainer.addView(card);
        }
    }

    private void showError(String error) {
        mainHandler.post(() -> Toast.makeText(this, error, Toast.LENGTH_LONG).show());
    }
}
