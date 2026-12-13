/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.logging;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

/// The watchdog of the event dispatch thread, with short delays.
class EventDispatchWatchdogTest {

    @Test
    void aBlockedEventDispatchThreadIsReportedWithItsStack() throws Exception {
        Logger logger = Logger.getLogger(EventDispatchWatchdog.class.getName());
        List<LogRecord> records = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public synchronized void publish(LogRecord r) {
                records.add(r);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        Level oldLevel = logger.getLevel();
        logger.setLevel(Level.ALL);
        logger.addHandler(handler);
        // Checks every 50 ms, reports after 300 ms; no busy report.
        EventDispatchWatchdog watchdog = new EventDispatchWatchdog(50, 300, 600_000, 10_000);
        Thread thread = watchdog.startThread();
        try {
            // Let the watchdog meet the EDT.
            EventQueue.invokeAndWait(() -> {
            });
            Thread.sleep(200);
            EventQueue.invokeAndWait(EventDispatchWatchdogTest::blockTheEventDispatchThread);
            // The watchdog sees that the EDT answers again at its next check.
            Thread.sleep(300);
        } finally {
            thread.interrupt();
            thread.join(2_000);
            logger.removeHandler(handler);
            logger.setLevel(oldLevel);
        }
        List<String> messages;
        synchronized (handler) {
            messages = records.stream().map(LogRecord::getMessage).toList();
        }
        assertTrue(messages.stream().anyMatch(m -> m.startsWith("The event dispatch thread has not answered")
                && m.contains("blockTheEventDispatchThread")), () -> "No report with the stack: " + messages);
        assertTrue(messages.stream().anyMatch(m -> m.startsWith("The event dispatch thread is back to normal")),
                () -> "No end of freeze: " + messages);
    }

    private static void blockTheEventDispatchThread() {
        try {
            Thread.sleep(1_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
