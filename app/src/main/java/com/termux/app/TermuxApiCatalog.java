package com.termux.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Command palette entries for Termux:API, the add-on that exposes Android hardware and services to
 * the shell. The binaries come from the {@code termux-api} package and talk to the separate
 * Termux:API app, so every entry here is gated on both being present.
 *
 * <p>Commands that would send something to a person, place a call, or post a notification are only
 * ever typed, never run. That follows the same rule as the rest of the palette: the user reads the
 * command before it does anything irreversible.
 */
public final class TermuxApiCatalog {

    /** These entries are long and mostly read-only, so they are marked search-only in the palette. */
    public static final boolean SEARCH_ONLY = true;

    public static final String BINARY = "termux-api";
    public static final String NOTIFICATION_BINARY = "termux-notification";
    public static final String PROJECT_URL = "https://github.com/termux/termux-api";

    private TermuxApiCatalog() {}

    /**
     * @param installed whether the {@code termux-api} package is installed
     * @param companionInstalled whether the Termux:API app is on the device, which the package
     *                          alone cannot tell us; the two are installed separately
     */
    public static List<ShellAction> items(boolean installed, boolean companionInstalled) {
        List<ShellAction> items = new ArrayList<>();
        if (!installed) {
            items.add(new ShellAction("Termux:API: Install the commands", "pkg install -y " + BINARY, false));
            items.add(new ShellAction("Termux:API: Get the companion app", "xdg-open " + PROJECT_URL, false));
            return items;
        }
        items.add(new ShellAction("Termux:API: List everything the API can do", BINARY + " --help", true));
        if (!companionInstalled) {
            items.add(new ShellAction("Termux:API: Install the companion app", "xdg-open " + PROJECT_URL, false));
            return items;
        }

        // Hardware. Read-only ones run; anything capturing or emitting is typed only.
        items.add(new ShellAction("Termux:API: List cameras", "termux-camera-info", true));
        items.add(new ShellAction("Termux:API: Take a photo…", "termux-camera-photo -c 0 ", false));
        items.add(new ShellAction("Termux:API: Current location", "termux-location -r once", true));
        items.add(new ShellAction("Termux:API: List sensors", "termux-sensor -l", true));
        items.add(new ShellAction("Termux:API: Read the accelerometer", "termux-sensor -s android.sensor.accelerometer -n 10", true));
        items.add(new ShellAction("Termux:API: Toggle the torch", "termux-torch ", false));
        items.add(new ShellAction("Termux:API: Screenshot", "termux-screenshot -f /sdcard/screenshot.png", false));
        items.add(new ShellAction("Termux:API: Vibrate", "termux-vibrate -d 1000", true));
        items.add(new ShellAction("Termux:API: Record audio…", "termux-microphone-record ", false));

        // Notifications and sharing. Sending is typed so the user can edit the text first.
        items.add(new ShellAction("Termux:API: Send a notification…", NOTIFICATION_BINARY + " --title 'Termux Neo' --content ", false));
        items.add(new ShellAction("Termux:API: List notifications", "termux-notification-list", true));
        items.add(new ShellAction("Termux:API: Toast…", "termux-toast ", false));
        items.add(new ShellAction("Termux:API: Share text…", "termux-share -a send ", false));
        items.add(new ShellAction("Termux:API: Set the wallpaper from a file…", "termux-wallpaper -f ", false));
        items.add(new ShellAction("Termux:API: Speak some text…", "termux-tts-speak ", false));

        // Audio and input.
        items.add(new ShellAction("Termux:API: Set the volume…", "termux-volume ", false));
        items.add(new ShellAction("Termux:API: Speak and save to a file…", "termux-tts ", false));
        items.add(new ShellAction("Termux:API: Show a text prompt dialog", "termux-dialog -t 'Enter something' -i 'text' ", false));
        items.add(new ShellAction("Termux:API: Show a confirmation dialog", "termux-dialog -t 'Are you sure?' -i 'this cannot be undone'", false));

        // Telephony and contacts. These reach other people, so they are typed and never run.
        items.add(new ShellAction("Termux:API: List contacts", "termux-contact-list", true));
        items.add(new ShellAction("Termux:API: Recent calls", "termux-call-log -l 20", true));
        items.add(new ShellAction("Termux:API: Read the recent SMS inbox", "termux-sms-list -t inbox -l 10", true));
        items.add(new ShellAction("Termux:API: Send an SMS…", "termux-sms-send -n ", false));
        items.add(new ShellAction("Termux:API: Dial a number…", "termux-telephony-call ", false));
        items.add(new ShellAction("Termux:API: Telephony device info", "termux-telephony-deviceinfo", true));
        items.add(new ShellAction("Termux:API: Cell tower info", "termux-telephony-cellinfo", true));

        // System. These are the everyday ones people reach for most.
        items.add(new ShellAction("Termux:API: Battery status", "termux-battery-status", true));
        items.add(new ShellAction("Termux:API: Set the brightness…", "termux-brightness ", false));
        items.add(new ShellAction("Termux:API: Keep the screen on", "termux-keep-screen-on start", true));
        items.add(new ShellAction("Termux:API: Stop keeping the screen on", "termux-keep-screen-on stop", false));
        items.add(new ShellAction("Termux:API: Open a file or URL…", "termux-open ", false));
        items.add(new ShellAction("Termux:API: Lock the screen", "termux-lock-scheduler -l 30", false));
        items.add(new ShellAction("Termux:API: Wake the screen", "termux-wake-lock", true));
        items.add(new ShellAction("Termux:API: Wi-Fi connection info", "termux-wifi-connectioninfo", true));
        items.add(new ShellAction("Termux:API: Scan for Wi-Fi networks", "termux-wifi-scaninfo", true));
        items.add(new ShellAction("Termux:API: Toggle Wi-Fi", "termux-wifi-enable ", false));
        items.add(new ShellAction("Termux:API: Fingerprint prompt", "termux-fingerprint", false));
        items.add(new ShellAction("Termux:API: NFC tag info", "termux-nfc-info", true));
        items.add(new ShellAction("Termux:API: USB devices", "termux-usb-devices", true));
        items.add(new ShellAction("Termux:API: List storage volumes", "termux-storage-get ", false));
        items.add(new ShellAction("Termux:API: Scan a file into the media store", "termux-media-scanner ", false));
        return items;
    }
}
