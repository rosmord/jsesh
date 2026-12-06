/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

/// The application-side logging configuration.
class JSeshLoggingTest {

    @Test
    void loggerNamesAreAbbreviated() {
        assertEquals("j.a.app.AbstractView",
                JSeshLogging.OneLineFormatter.shortName("jhd.applicationframework.app.AbstractView"));
        assertEquals("stderr", JSeshLogging.OneLineFormatter.shortName("stderr"));
        assertEquals("root", JSeshLogging.OneLineFormatter.shortName(""));
    }

    @Test
    void aSingleLevelAppliesToJSeshLoggers() {
        Logger logger = Logger.getLogger("jsesh");
        Level old = logger.getLevel();
        try {
            JSeshLogging.applyLevelProperty("fine");
            assertEquals(Level.FINE, logger.getLevel());
        } finally {
            logger.setLevel(old);
        }
    }

    @Test
    void namedLevelsApplyToTheirLogger() {
        Logger logger = Logger.getLogger("jhd.applicationframework.app");
        Level old = logger.getLevel();
        try {
            JSeshLogging.applyLevelProperty("jhd.applicationframework.app=FINEST, wrong=NOTALEVEL");
            assertEquals(Level.FINEST, logger.getLevel());
        } finally {
            logger.setLevel(old);
        }
    }

    /// A stack trace printed on the redirected `System.err` becomes one record,
    /// and is still copied to the original stream.
    @Test
    void aStackTraceIsOneRecord() throws IOException, InterruptedException {
        Logger logger = Logger.getLogger("test.stderr." + System.nanoTime());
        logger.setUseParentHandlers(false);
        List<LogRecord> records = new ArrayList<>();
        logger.addHandler(new Handler() {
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
        });
        ByteArrayOutputStream copy = new ByteArrayOutputStream();
        PrintStream err = new PrintStream(
                new LoggingOutputStream(new PrintStream(copy, true), logger, Level.WARNING), true);

        err.println("a plain line");
        new IllegalStateException("boom", new RuntimeException("cause")).printStackTrace(err);
        err.println("another line");
        err.close();

        synchronized (logger.getHandlers()[0]) {
            assertEquals(3, records.size(), records.toString());
            assertEquals("a plain line", records.get(0).getMessage());
            String trace = records.get(1).getMessage();
            assertTrue(trace.startsWith("java.lang.IllegalStateException: boom"), trace);
            assertTrue(trace.contains("Caused by: java.lang.RuntimeException: cause"), trace);
            assertEquals("another line", records.get(2).getMessage());
        }
        assertTrue(copy.toString().contains("IllegalStateException"));
    }
}
