package com.termux.app;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Single background thread for the palette's disk reads.
 *
 * <p>Deliberately single-threaded and unbounded: the work is a handful of small file reads per
 * palette open, so a pool would only add contention on a phone's two or four cores.
 */
final class IO {

    private static final Executor EXECUTOR = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "termux-neo-palette-io");
            thread.setPriority(Thread.NORM_PRIORITY - 1);
            // Palette reads must never keep the Android process alive after its activities stop.
            thread.setDaemon(true);
            return thread;
        }
    });

    private IO() {}

    static void execute(Runnable runnable) {
        EXECUTOR.execute(runnable);
    }
}
