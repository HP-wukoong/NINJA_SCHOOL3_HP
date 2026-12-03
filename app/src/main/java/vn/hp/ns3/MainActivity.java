package vn.hp.ns3;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import javax.microedition.media.Manager;

import vn.hp.ns3.core.Cheat;
import vn.hp.ns3.core.Launcher;

public final class MainActivity extends Activity implements GameView.Listener {
    private static AndroidPlatform platform;
    private GameView view;
    private SharedPreferences prefs;
    private HPMenu menu;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("hp", MODE_PRIVATE);
        applyOrientation(this, prefs.getInt("orient", 0));
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            w.getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        view = new GameView(this, this);
        view.alpha = prefs.getInt("alpha", 55) / 100f;
        view.showKeypad = prefs.getBoolean("keypad", true);
        view.smooth = prefs.getBoolean("smooth", false);
        view.vibrate = prefs.getBoolean("vibrate", true);
        setContentView(view);
        hideBars();

        Manager.masterVolume = prefs.getInt("vol", -1);
        if (platform == null) platform = new AndroidPlatform(this);
        platform.activity = this;
        platform.view = view;
        Launcher.start(platform);
        view.requestFocus();
    }

    static void applyOrientation(Activity a, int mode) {
        a.setRequestedOrientation(mode == 0 ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                : mode == 1 ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
    }

    private void hideBars() {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) hideBars();
    }

    @Override
    public void onOpenMenu() {
        view.releaseAll();
        if (menu == null) menu = new HPMenu(this, view, prefs, () -> { hideBars(); view.requestFocus(); });
        menu.show();
    }

    @Override
    public void onBackPressed() {
        onOpenMenu();
    }

    @Override
    protected void onPause() {
        super.onPause();
        view.releaseAll();
        Cheat.requestSave();
        Cheat.paused = true;
        Manager.Registry.appPaused(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideBars();
        Cheat.paused = false;
        Manager.Registry.appPaused(false);
    }

    @Override
    protected void onDestroy() {
        if (platform != null && platform.activity == this) {
            platform.view = null;
            platform.activity = null;
        }
        super.onDestroy();
    }
}
