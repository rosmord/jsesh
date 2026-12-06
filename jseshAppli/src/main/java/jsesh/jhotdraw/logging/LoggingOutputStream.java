package jsesh.jhotdraw.logging;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/// An output stream which copies everything to another stream (typically the
/// original `System.err`) and sends each line to a logger.
///
/// Used to keep the old `printStackTrace()` and `System.err.println` calls in
/// the log file, until they are replaced by proper logging calls.
///
/// A stack trace is printed line by line; to keep it as *one* record, the lines
/// which look like continuation lines (starting with a tab, `Caused by:` or
/// `...`) are kept with the previous line. The whole block is logged when a
/// new non-continuation line starts, or after a short delay without output.
final class LoggingOutputStream extends OutputStream {

    private final PrintStream copy;
    private final Logger logger;
    private final Level level;
    private final Charset charset;
    private final ByteArrayOutputStream line = new ByteArrayOutputStream(256);
    private final StringBuilder block = new StringBuilder();

    /// Guards against a loop if the logging system itself writes to System.err.
    private final ThreadLocal<Boolean> logging = ThreadLocal.withInitial(() -> false);

    LoggingOutputStream(PrintStream copy, Logger logger, Level level) {
        this.copy = copy;
        this.logger = logger;
        this.level = level;
        this.charset = copy.charset();
    }

    /// Publishes a pending stack trace when nothing more is written.
    private static final ScheduledExecutorService TIMER
            = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "stderr-to-log");
                t.setDaemon(true);
                return t;
            });

    private static final long BLOCK_DELAY_MS = 300;

    private ScheduledFuture<?> pendingPublication;

    @Override
    public synchronized void write(int b) {
        copy.write(b);
        if (b == '\n') {
            endLine();
        } else if (b != '\r') {
            line.write(b);
        }
    }

    @Override
    public synchronized void write(byte[] b, int off, int len) {
        copy.write(b, off, len);
        for (int i = off; i < off + len; i++) {
            byte c = b[i];
            if (c == '\n') {
                endLine();
            } else if (c != '\r') {
                line.write(c);
            }
        }
    }

    @Override
    public synchronized void flush() {
        copy.flush();
    }

    @Override
    public synchronized void close() {
        publishBlock();
    }

    private void endLine() {
        String text = line.toString(charset);
        line.reset();
        if (isContinuation(text) && block.length() > 0) {
            block.append(System.lineSeparator()).append(text);
        } else {
            publishBlock();
            block.append(text);
            if (!looksLikeExceptionStart(text)) {
                // An ordinary line: no continuation expected, publish now.
                publishBlock();
            }
        }
        if (block.length() > 0) {
            if (pendingPublication != null) {
                pendingPublication.cancel(false);
            }
            pendingPublication = TIMER.schedule(this::delayedPublication,
                    BLOCK_DELAY_MS, TimeUnit.MILLISECONDS);
        }
    }

    private synchronized void delayedPublication() {
        publishBlock();
    }

    private static boolean isContinuation(String text) {
        return text.startsWith("\t") || text.startsWith("    at ")
                || text.startsWith("Caused by:") || text.startsWith("Suppressed:")
                || text.startsWith("\tSuppressed:") || text.startsWith("...")
                || text.startsWith("\t...");
    }

    /// First line of a stack trace, as written by `Throwable.printStackTrace()`:
    /// `java.io.IOException: message`, `Exception in thread "x" ...`.
    private static boolean looksLikeExceptionStart(String text) {
        if (text.startsWith("Exception in thread")) {
            return true;
        }
        int colon = text.indexOf(':');
        String head = colon < 0 ? text : text.substring(0, colon);
        return !head.contains(" ") && head.contains(".")
                && (head.endsWith("Exception") || head.endsWith("Error")
                || head.endsWith("Throwable"));
    }

    private void publishBlock() {
        if (block.length() == 0) {
            return;
        }
        String message = block.toString();
        block.setLength(0);
        if (logging.get()) {
            return;
        }
        logging.set(true);
        try {
            logger.log(level, message);
        } finally {
            logging.set(false);
        }
    }
}
