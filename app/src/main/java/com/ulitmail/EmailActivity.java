package com.ulitmail;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EmailActivity extends AppCompatActivity {
    private MailAccount currentAccount;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private List<EmailMessage> messageList = new ArrayList<>();
    private EmailAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvEmptyTip;

    private static final int MD3_SURFACE = Color.parseColor("#FEF7FF");
    private static final int MD3_SURFACE_CONTAINER = Color.parseColor("#F3EDF7");
    private static final int MD3_PRIMARY = Color.parseColor("#6750A4");
    private static final int MD3_ON_PRIMARY = Color.parseColor("#FFFFFF");
    private static final int MD3_ON_SURFACE = Color.parseColor("#1D1B20");
    private static final int MD3_OUTLINE = Color.parseColor("#79747E");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getIntent() != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                currentAccount = getIntent().getSerializableExtra("account", MailAccount.class);
            } else {
                currentAccount = (MailAccount) getIntent().getSerializableExtra("account");
            }
        }

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(MD3_SURFACE);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setPadding(32, 48, 32, 24);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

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
        mainLayout.addView(topBar);

        Button btnRefresh = new Button(this);
        btnRefresh.setText("🔄 刷新收件箱");
        btnRefresh.setTextColor(MD3_ON_PRIMARY);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(MD3_PRIMARY);
        btnBg.setCornerRadius(50);
        btnRefresh.setBackground(btnBg);

        LinearLayout.LayoutParams refreshLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 120);
        refreshLp.setMargins(48, 16, 48, 24);
        btnRefresh.setLayoutParams(refreshLp);
        btnRefresh.setOnClickListener(v -> loadMessages());
        mainLayout.addView(btnRefresh);

        FrameLayout centerContainer = new FrameLayout(this);
        LinearLayout.LayoutParams centerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        centerContainer.setLayoutParams(centerLp);

        progressBar = new ProgressBar(this);
        FrameLayout.LayoutParams pbLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        pbLp.gravity = Gravity.CENTER;
        progressBar.setLayoutParams(pbLp);
        centerContainer.addView(progressBar);

        tvEmptyTip = new TextView(this);
        tvEmptyTip.setText("收件箱为空\n等待新邮件中...");
        tvEmptyTip.setGravity(Gravity.CENTER);
        tvEmptyTip.setTextColor(MD3_OUTLINE);
        tvEmptyTip.setTextSize(16);
        tvEmptyTip.setVisibility(View.GONE);
        FrameLayout.LayoutParams tipLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        tipLp.gravity = Gravity.CENTER;
        tvEmptyTip.setLayoutParams(tipLp);
        centerContainer.addView(tvEmptyTip);

        RecyclerView recyclerView = new RecyclerView(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setPadding(32, 0, 32, 32);
        recyclerView.setClipToPadding(false);

        adapter = new EmailAdapter();
        recyclerView.setAdapter(adapter);
        centerContainer.addView(recyclerView);

        mainLayout.addView(centerContainer);
        setContentView(mainLayout);

        loadMessages();
    }

    private void loadMessages() {
        if (currentAccount == null || currentAccount.token == null) {
            Toast.makeText(this, "无效的账号 Token", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvEmptyTip.setVisibility(View.GONE);

        MailApi.fetchMessages(currentAccount.token, new MailApi.ApiCallback<List<EmailMessage>>() {
            @Override
            public void onSuccess(List<EmailMessage> result) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    messageList = result;
                    adapter.notifyDataSetChanged();
                    if (messageList.isEmpty()) {
                        tvEmptyTip.setVisibility(View.VISIBLE);
                    }
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(EmailActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void fetchAndShowDetail(String messageId) {
        progressBar.setVisibility(View.VISIBLE);
        MailApi.getMessageDetail(currentAccount.token, messageId, new MailApi.ApiCallback<EmailMessage>() {
            @Override
            public void onSuccess(EmailMessage detailMsg) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    showEmailDetailDialog(detailMsg);
                });
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(EmailActivity.this, "读取失败: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showEmailDetailDialog(EmailMessage msg) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(32, 32, 32, 32);
        container.setBackgroundColor(MD3_SURFACE);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(32, 32, 32, 32);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(MD3_SURFACE_CONTAINER);
        cardBg.setCornerRadius(32);
        card.setBackground(cardBg);

        TextView tvSubject = new TextView(this);
        tvSubject.setText(msg.subject);
        tvSubject.setTextSize(18);
        tvSubject.setTypeface(null, Typeface.BOLD);
        tvSubject.setTextColor(MD3_ON_SURFACE);
        card.addView(tvSubject);

        TextView tvFrom = new TextView(this);
        tvFrom.setText("来自: " + msg.from);
        tvFrom.setTextSize(12);
        tvFrom.setTextColor(MD3_OUTLINE);
        LinearLayout.LayoutParams fromLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fromLp.setMargins(0, 8, 0, 20);
        tvFrom.setLayoutParams(fromLp);
        card.addView(tvFrom);

        String code = extractVerificationCode(msg.intro);
        if (code != null && !code.isEmpty()) {
            LinearLayout codeBox = new LinearLayout(this);
            codeBox.setOrientation(LinearLayout.VERTICAL);
            codeBox.setGravity(Gravity.CENTER);
            codeBox.setPadding(24, 20, 24, 20);

            GradientDrawable codeBg = new GradientDrawable();
            codeBg.setColor(Color.parseColor("#E8DEF8"));
            codeBg.setCornerRadius(20);
            codeBox.setBackground(codeBg);

            LinearLayout.LayoutParams codeLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            codeLp.setMargins(0, 10, 0, 20);
            codeBox.setLayoutParams(codeLp);

            TextView tvCodeTip = new TextView(this);
            tvCodeTip.setText("🔑 检测到验证码 (点击可快速复制)");
            tvCodeTip.setTextSize(11);
            tvCodeTip.setTextColor(MD3_PRIMARY);

            TextView tvCodeValue = new TextView(this);
            tvCodeValue.setText(code);
            tvCodeValue.setTextSize(26);
            tvCodeValue.setTypeface(null, Typeface.BOLD);
            tvCodeValue.setTextColor(MD3_PRIMARY);

            codeBox.addView(tvCodeTip);
            codeBox.addView(tvCodeValue);

            codeBox.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("code", code));
                Toast.makeText(this, "验证码已复制: " + code, Toast.LENGTH_SHORT).show();
            });

            card.addView(codeBox);
        }

        ScrollView scrollView = new ScrollView(this);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 650);
        scrollView.setLayoutParams(scrollLp);

        TextView tvContent = new TextView(this);
        tvContent.setText(msg.intro);
        tvContent.setTextSize(14);
        tvContent.setLineSpacing(8f, 1.1f);
        tvContent.setTextColor(MD3_ON_SURFACE);

        scrollView.addView(tvContent);
        card.addView(scrollView);
        container.addView(card);

        new AlertDialog.Builder(this)
                .setView(container)
                .setPositiveButton("关闭", null)
                .show();
    }

    private String extractVerificationCode(String text) {
        if (text == null) return null;
        Pattern pattern = Pattern.compile("(?i)(?:验证码|code|pin|verification)[\\s:：]*([a-zA-Z0-9]{4,8})");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }

        Pattern numPattern = Pattern.compile("(?<!\\d)\\d{6}(?!\\d)");
        Matcher numMatcher = numPattern.matcher(text);
        if (numMatcher.find()) {
            return numMatcher.group();
        }
        return null;
    }

    private class EmailAdapter extends RecyclerView.Adapter<EmailAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LinearLayout card = new LinearLayout(EmailActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(32, 24, 32, 24);

            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(MD3_SURFACE_CONTAINER);
            cardBg.setCornerRadius(24);
            card.setBackground(cardBg);

            RecyclerView.LayoutParams cardLp = new RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT);
            cardLp.setMargins(0, 12, 0, 12);
            card.setLayoutParams(cardLp);

            return new ViewHolder(card);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            EmailMessage msg = messageList.get(position);
            holder.tvFrom.setText(msg.from);
            holder.tvSubject.setText(msg.subject);

            holder.itemView.setOnClickListener(v -> fetchAndShowDetail(msg.id));
        }

        @Override
        public int getItemCount() {
            return messageList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvFrom;
            TextView tvSubject;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                LinearLayout layout = (LinearLayout) itemView;

                tvFrom = new TextView(EmailActivity.this);
                tvFrom.setTextSize(12);
                tvFrom.setTextColor(MD3_PRIMARY);
                layout.addView(tvFrom);

                tvSubject = new TextView(EmailActivity.this);
                tvSubject.setTextSize(15);
                tvSubject.setTypeface(null, Typeface.BOLD);
                tvSubject.setTextColor(MD3_ON_SURFACE);
                LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                subLp.topMargin = 6;
                tvSubject.setLayoutParams(subLp);
                layout.addView(tvSubject);
            }
        }
    }
}
