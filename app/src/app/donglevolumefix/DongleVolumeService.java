package app.donglevolumefix;

import android.accessibilityservice.AccessibilityService;
import android.media.AudioManager;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/**
 * The Apple USB-C to 3.5 mm adapter (USB 05ac:110a) reports a volume key as pressed but
 * never reports it released until the next button press. Android treats that as a held key
 * and auto-repeats it, so the volume runs to max or zero.
 *
 * This service swallows every volume key event from that adapter and turns each fresh
 * press (ACTION_DOWN) into exactly one volume step. The late ACTION_UP events are dropped,
 * and because the DOWN never reaches the input dispatcher, no auto-repeat is generated.
 */
public class DongleVolumeService extends AccessibilityService {
    static final int APPLE_VENDOR_ID = 0x05ac;
    static final int APPLE_USBC_HEADPHONE_ADAPTER = 0x110a;

    private AudioManager audio;

    @Override
    protected void onServiceConnected() {
        audio = getSystemService(AudioManager.class);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        final int direction;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_VOLUME_UP:
                direction = AudioManager.ADJUST_RAISE;
                break;
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                direction = AudioManager.ADJUST_LOWER;
                break;
            default:
                return false;
        }
        if (!isAppleAdapter(InputDevice.getDevice(event.getDeviceId()))) {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            // Same call the system makes for the phone's own volume rocker: picks the
            // active stream (music, call, ...) and shows the volume panel.
            audio.adjustSuggestedStreamVolume(
                    direction, AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI);
        }
        return true;
    }

    static boolean isAppleAdapter(InputDevice device) {
        return device != null
                && device.getVendorId() == APPLE_VENDOR_ID
                && device.getProductId() == APPLE_USBC_HEADPHONE_ADAPTER;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
