package com.liskovsoft.smartyoutubetv2.tv.ui.adddevice;

import android.os.Bundle;
import com.liskovsoft.smartyoutubetv2.tv.R;
import androidx.leanback.app.GuidedStepSupportFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class AddDeviceActivity extends LeanbackActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.amos_add_device);
        if (null == savedInstanceState) {
            GuidedStepSupportFragment.addAsRoot(this, new AddDeviceFragment(), R.id.amos_device_content);
        }

        if (getPackageManager().hasSystemFeature(android.content.pm.PackageManager.FEATURE_TOUCHSCREEN)) {
            findViewById(R.id.amos_navigation_header).setVisibility(android.view.View.VISIBLE);
            findViewById(R.id.amos_close).setOnClickListener(v -> finish());
            findViewById(R.id.amos_back).setOnClickListener(v -> { onBackPressed(); });
        }
    }

    @Override
    public void finish() {
        super.finish();

        finishReally();
    }
}
