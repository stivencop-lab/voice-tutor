package dev.voicetutor;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class LearningActivityTest {
    @Test public void opensLessonsWithoutKeysAndReceivesContext() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            activity.findViewById(R.id.learn).performClick();
            var launch = shadowOf(activity).getNextStartedActivityForResult();
            assertEquals(LearningActivity.class.getName(), launch.intent.getComponent().getClassName());
            activity.onActivityResult(launch.requestCode, Activity.RESULT_OK,
                    new Intent().putExtra("lesson", "SQL · Filtrar filas"));
            LinearLayout messages = activity.findViewById(R.id.messages);
            assertEquals("SQL · Filtrar filas", ((TextView) messages.getChildAt(2)).getText().toString());
            activity.findViewById(R.id.reset).performClick();
            assertEquals(2, messages.getChildCount());
            assertEquals(View.VISIBLE, messages.getChildAt(0).getVisibility());
        }
    }

    @Test public void packagedLessonsRunWithoutFileOrNetworkAccess() {
        try (var controller = Robolectric.buildActivity(LearningActivity.class).setup()) {
            ViewGroup content = controller.get().findViewById(android.R.id.content);
            WebView view = (WebView) ((ViewGroup) content.getChildAt(0)).getChildAt(0);
            assertFalse(view.getSettings().getAllowContentAccess());
            assertFalse(view.getSettings().getAllowFileAccess());
            assertTrue(view.getSettings().getBlockNetworkLoads());
            assertTrue(view.getSettings().getDomStorageEnabled());
            assertTrue(shadowOf(view).getLastLoadDataWithBaseURL().data.contains("Fundamentos"));
        }
    }
}
