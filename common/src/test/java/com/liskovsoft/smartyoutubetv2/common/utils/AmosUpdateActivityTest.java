package com.liskovsoft.smartyoutubetv2.common.utils;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class AmosUpdateActivityTest {
    @Test public void restoredScreenDoesNotDownloadAndResetsProgress() {
        // Supply saved state so no network work or automatic installation can start.
        org.robolectric.android.controller.ActivityController<AmosUpdateActivity> controller = Robolectric.buildActivity(AmosUpdateActivity.class)
                .create(new Bundle()).start().resume().visible();
        AmosUpdateActivity activity = controller.get();
        android.view.ViewGroup content = activity.findViewById(android.R.id.content);
        LinearLayout root = (LinearLayout) content.getChildAt(0);
        TextView status = (TextView) root.getChildAt(0);
        ProgressBar progress = (ProgressBar) root.getChildAt(1);
        Button retry = (Button) root.getChildAt(2);
        assertTrue(activity.active());
        assertEquals(View.VISIBLE, retry.getVisibility());
        activity.showStatus("100%", 100);
        assertEquals(100, progress.getProgress());
        assertEquals(View.GONE, retry.getVisibility());
        activity.end("Cancelled");
        assertEquals("Cancelled", status.getText().toString());
        assertEquals(View.GONE, progress.getVisibility());
        assertEquals(View.VISIBLE, retry.getVisibility());
        activity.showStatus("50%", 50);
        controller.pause();
        assertFalse(activity.active());
        controller.resume();
        assertEquals(View.GONE, progress.getVisibility());
        assertEquals(View.VISIBLE, retry.getVisibility());
        root.getChildAt(3).performClick();
        assertTrue(activity.isFinishing());
        controller.pause().stop().destroy();
    }
}
