package dev.voicetutor;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.content.pm.PackageManager;
import android.view.ViewGroup;
import android.webkit.WebView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class LessonBridgeTest {

    private WebView webView(MainActivity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        return (WebView) ((ViewGroup) content.getChildAt(0)).getChildAt(0);
    }

    @Test public void permissionIsOnDemandAndDenialNotifiesOnlyTheCurrentTurn() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            var web = shadowOf(webView(activity));
            var bridge = (MainActivity.Device) web.getJavascriptInterface("LessonDevice");
            assertNull(shadowOf(activity).getLastRequestedPermission());
            assertEquals("", bridge.provider());
            bridge.listen("en-US", 8);
            assertNotNull(shadowOf(activity).getLastRequestedPermission());
            String[] mic = {Manifest.permission.RECORD_AUDIO};
            int[] denied = {PackageManager.PERMISSION_DENIED};
            activity.onRequestPermissionsResult(1, mic, denied);
            String denial = web.getLastEvaluatedJavascript();
            assertTrue(denial.contains("miloEvent(8,\"error\""));
        }
    }

    @Test public void latePermissionResultCannotResumeACancelledTurn() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            var web = shadowOf(webView(activity));
            var bridge = (MainActivity.Device) web.getJavascriptInterface("LessonDevice");
            bridge.record(10);
            assertNotNull(shadowOf(activity).getLastRequestedPermission());
            bridge.stop();
            activity.onRequestPermissionsResult(1, new String[]{Manifest.permission.RECORD_AUDIO},
                    new int[]{PackageManager.PERMISSION_DENIED});
            assertNull(web.getLastEvaluatedJavascript());
        }
    }

    @Test public void packagedLessonsRunWithoutFileOrNetworkAccess() {
        try (var controller = Robolectric.buildActivity(MainActivity.class).setup()) {
            WebView view = webView(controller.get());
            assertFalse(view.getSettings().getAllowContentAccess());
            assertFalse(view.getSettings().getAllowFileAccess());
            assertTrue(view.getSettings().getBlockNetworkLoads());
            assertTrue(view.getSettings().getDomStorageEnabled());
            assertTrue(shadowOf(view).getLastLoadDataWithBaseURL().data.contains("Fundamentos"));
            assertTrue(shadowOf(view).getLastLoadDataWithBaseURL().data.contains("welcomeForm"));
            assertNotNull(shadowOf(view).getJavascriptInterface("LessonDevice"));
        }
    }
}
