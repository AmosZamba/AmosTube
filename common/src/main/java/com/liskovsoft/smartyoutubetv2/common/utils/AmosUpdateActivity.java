package com.liskovsoft.smartyoutubetv2.common.utils;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.view.Gravity;

public final class AmosUpdateActivity extends Activity {
    private Button retry;
    private volatile boolean active;
    private boolean first;
    private boolean installer;
    static final boolean CS = "cs".equals(java.util.Locale.getDefault().getLanguage());

    boolean active() { return active && !isFinishing() && !isDestroyed(); }

    @Override protected void onResume() {
        super.onResume();
        active = true;
        if (installer) {
            installer = false;
            end(CS ? "Instalace nebyla dokončena" : "Installation not completed");
        } else if (first) {
            first = false;
            AmosGithubUpdater.check(this);
        }
    }

    @Override protected void onPause() {
        active = false;
        AmosGithubUpdater.cancel(this);
        if (!installer && retry.getVisibility() != android.view.View.VISIBLE)
            end(CS ? "Aktualizace přerušena" : "Update interrupted");
        super.onPause();
    }

    void launch(java.io.File apk) {
        android.net.Uri uri = com.liskovsoft.sharedutils.helpers.FileHelpers.getFileUri(this, apk);
        if (uri == null) throw new IllegalStateException();
        android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(intent);
        installer = true;
        showStatus(CS ? "Otevírám instalátor…" : "Opening installer…", -1);
    }

    void end(String message) {
        showStatus(message, -1);
        retry.setVisibility(android.view.View.VISIBLE);
    }

    private TextView status;
    private ProgressBar progress;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad,pad,pad,pad);
        root.setBackgroundColor(0xff202124);
        status = new TextView(this);
        status.setTextColor(0xffffffff);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        root.addView(status);
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(android.view.View.GONE);
        root.addView(progress,new LinearLayout.LayoutParams(-1,-2));
        retry = new Button(this);
        retry.setText(CS ? "Zkusit znovu" : "Retry");
        retry.setOnClickListener(v -> AmosGithubUpdater.check(this));
        root.addView(retry);
        Button back = new Button(this);
        back.setText("cs".equals(java.util.Locale.getDefault().getLanguage()) ? "Zavřít" : "Close");
        back.setOnClickListener(v -> finish());
        root.addView(back);
        setContentView(root);
        first = state == null;
        if (!first) end(CS ? "Aktualizace přerušena" : "Update interrupted");
    }
    public void showStatus(String message, int percent) {
        if (isFinishing() || status == null) return;
        retry.setVisibility(android.view.View.GONE);
        status.setText(message);
        progress.setVisibility(percent >= 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        if (percent >= 0) progress.setProgress(percent);
    }
}
