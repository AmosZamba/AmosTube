package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.os.Bundle;
import androidx.leanback.app.GuidedStepSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class SignInActivity extends LeanbackActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        boolean beta = ("eu.haamos.amostube.beta".equals(getPackageName()) || "eu.haamos.amostube".equals(getPackageName()));
        if (beta) {
            setContentView(com.liskovsoft.smartyoutubetv2.tv.R.layout.amos_add_device);
            android.view.View nav = findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.amos_navigation_header);
            nav.setVisibility(android.view.View.VISIBLE);
            nav.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.amos_back).setOnClickListener(v -> onBackPressed());
            nav.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.amos_close).setOnClickListener(v -> finishReally());
        }
        if (null == savedInstanceState) {
            GuidedStepSupportFragment.addAsRoot(this, new SignInFragment(), beta ? com.liskovsoft.smartyoutubetv2.tv.R.id.amos_device_content : android.R.id.content);
        }
    }

    @Override
    public void finish() {
        super.finish();

        finishReally();
    }
}
