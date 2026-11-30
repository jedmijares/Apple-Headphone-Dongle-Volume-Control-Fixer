package app.donglevolumefix;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.InputDevice;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shows whether the fix is active and links to the accessibility settings to turn it on. */
public class MainActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);
        root.setFitsSystemWindows(true);

        status = new TextView(this);
        status.setTextSize(18);
        root.addView(status);

        Button open = new Button(this);
        open.setText("Open accessibility settings");
        open.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(open);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean enabled = isServiceEnabled();
        boolean plugged = isAdapterConnected();
        status.setText(
                (enabled ? "✅ Fix is ON." : "❌ Fix is OFF. Turn on \"Dongle Volume Fix\" in "
                        + "Settings → Accessibility (it may be under \"Installed apps\" or "
                        + "\"Downloaded apps\").")
                + "\n\n"
                + (plugged ? "Apple USB-C headphone adapter: connected."
                        : "Apple USB-C headphone adapter: not connected.")
                + "\n");
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        ComponentName me = new ComponentName(this, DongleVolumeService.class);
        for (String s : enabled.split(":")) {
            ComponentName c = ComponentName.unflattenFromString(s);
            if (me.equals(c)) return true;
        }
        return false;
    }

    private static boolean isAdapterConnected() {
        for (int id : InputDevice.getDeviceIds()) {
            if (DongleVolumeService.isAppleAdapter(InputDevice.getDevice(id))) return true;
        }
        return false;
    }
}
