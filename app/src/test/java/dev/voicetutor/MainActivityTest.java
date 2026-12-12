package dev.voicetutor;

import static org.junit.Assert.*;

import android.app.AlertDialog;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class MainActivityTest {
    @Test public void firstLaunchOffersBothVoicesBeforeMicrophoneAccess() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            Button action = activity.findViewById(R.id.action);
            assertEquals("Configurar", action.getText().toString());
            action.performClick();
            AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(dialog.isShowing());
            ScrollView content = (ScrollView) org.robolectric.Shadows.shadowOf(dialog).getView();
            LinearLayout form = (LinearLayout) content.getChildAt(0);
            RadioGroup voices = (RadioGroup) form.getChildAt(1);
            assertEquals(Settings.GEMINI, voices.getChildAt(0).getTag());
            assertEquals(Settings.DEEPGRAM, voices.getChildAt(1).getTag());
            voices.getChildAt(1).performClick();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            assertTrue(dialog.isShowing());
            dialog.dismiss();
        }
    }
}
