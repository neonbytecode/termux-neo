package com.termux.app;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.termux.shared.termux.TermuxConstants;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Loads the installed package list off the UI thread.
 *
 * <p>The read is deliberately a plain file read of dpkg's status database rather than a
 * {@code dpkg-query} or {@code apt list} invocation. The database already lives inside the app's
 * own data directory, so nothing needs to be spawned, no terminal session is disturbed, and the
 * list cannot be blocked behind an {@code apt update}.
 *
 * <p>Installing is a different matter and is not done here. See {@link PackageManagerDialog}.
 */
public final class PackageStore {

    private static final String LOG_TAG = "PackageStore";

    /** dpkg records its state here, under the Termux prefix. */
    public static final String STATUS_DB_PATH = TermuxConstants.TERMUX_PREFIX_DIR_PATH
        + "/var/lib/dpkg/status";

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static volatile List<InstalledPackages.Entry> lastLoaded;

    /** Notified on the main thread once the list is available. */
    public interface Callback {
        void onLoaded(List<InstalledPackages.Entry> entries);

        void onFailed(String message);
    }

    public static File statusDatabase() {
        return new File(STATUS_DB_PATH);
    }

    /** True when the database is present, which is how a fresh bootstrap is told from a broken one. */
    public static boolean isAvailable() {
        return statusDatabase().isFile();
    }

    public static void load(final Callback callback) {
        EXECUTOR.execute(() -> {
            List<InstalledPackages.Entry> entries;
            try {
                entries = read();
            } catch (IOException | SecurityException e) {
                Log.w(LOG_TAG, "Could not read the dpkg status database", e);
                MAIN.post(() -> callback.onFailed(String.valueOf(e.getMessage())));
                return;
            }
            if (entries.isEmpty()) {
                MAIN.post(() -> callback.onFailed("No installed packages were found"));
                return;
            }
            lastLoaded = entries;
            MAIN.post(() -> callback.onLoaded(entries));
        });
    }

    /** Blocking read, for tests and for the rare caller already on a worker thread. */
    public static List<InstalledPackages.Entry> read() throws IOException {
        return InstalledPackages.parse(readText());
    }

    public static String readText() throws IOException {
        File file = statusDatabase();
        if (!file.isFile()) throw new IOException("The package database is missing. Run pkg update first.");
        long fileLength = file.length();
        if (fileLength > MAX_DB_BYTES)
            throw new IOException("The package database is larger than the supported 8 MB limit");
        InputStream in = new FileInputStream(file);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream((int) Math.max(8192L, fileLength));
            byte[] buffer = new byte[8192];
            int read;
            // The database is small today, but capping it means a corrupt or hostile file cannot
            // make the app allocate without bound.
            int total = 0;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > MAX_DB_BYTES)
                    throw new IOException("The package database is larger than the supported 8 MB limit");
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // Closing a read-only stream failing does not affect the result.
            }
        }
    }

    /** 8 MB is far above any realistic status database. */
    private static final int MAX_DB_BYTES = 8 * 1024 * 1024;

    /** The last successful read, or an empty list. Never blocks. */
    public static List<InstalledPackages.Entry> cached() {
        List<InstalledPackages.Entry> entries = lastLoaded;
        return entries == null ? new ArrayList<InstalledPackages.Entry>() : entries;
    }

    public static void invalidate() {
        lastLoaded = null;
    }
}
