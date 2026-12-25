package com.liskovsoft.smartyoutubetv2.tv.ui.channel;

import android.os.Bundle;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;

public class ChannelActivity extends LeanbackActivity {
    private static final String TAG = ChannelActivity.class.getSimpleName();
    private ChannelFragment mFragment;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_channel);
        android.view.View nav = findViewById(R.id.amos_navigation_header);
        if (nav != null) {
            nav.setVisibility(android.view.View.VISIBLE);
            nav.findViewById(R.id.amos_back).setOnClickListener(v -> onBackPressed());
            nav.findViewById(R.id.amos_close).setOnClickListener(v -> finishReally());
        }
        mFragment = (ChannelFragment) getSupportFragmentManager().findFragmentById(R.id.channel_fragment);
    }

    @Override
    public void finishReally() {
        super.finishReally();

        mFragment.onFinish();
    }
}
