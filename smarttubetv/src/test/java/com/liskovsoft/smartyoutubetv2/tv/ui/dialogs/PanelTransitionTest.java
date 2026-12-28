package com.liskovsoft.smartyoutubetv2.tv.ui.dialogs;

import android.app.Fragment;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = android.app.Application.class)
public class PanelTransitionTest {
    @Test public void touchPanelHasNoOverlappingLeanbackTransitions() {
        Fragment panel = new AppDialogFragment.AppPreferenceFragment();
        assertNotNull(panel.getEnterTransition());
        assertNotNull(panel.getExitTransition());
        AppDialogFragment.clearPanelTransitions(panel);
        assertNull(panel.getEnterTransition());
        assertNull(panel.getExitTransition());
        assertNull(panel.getReturnTransition());
        assertNull(panel.getReenterTransition());
    }
}
