package jsesh.jhotdraw.logging;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/// Configuration of the logging system for the JSesh *application*.
///
/// The library code (`jsesh`, `jhotdrawfw`...) only writes through
/// [System.Logger] and never configures anything: an application which embeds
/// JSesh keeps its own logging setup. This class, called first thing by
/// [jsesh.jhotdraw.Main], is the configuration of the standalone application,
/// with `java.util.logging` as back-end:
///
/// - the log is **always** written to a file, so that an ordinary session can
///   be analysed afterwards: `~/Library/Logs/JSesh` on macOS (visible in
///   Console.app), `%LOCALAPPDATA%\JSesh\logs` on Windows,
///   `$XDG_STATE_HOME/jsesh/logs` (or `~/.local/state/jsesh/logs`) elsewhere;
/// - one file per launch, `jsesh-0.log` being the most recent; the four
///   previous ones are kept (`jsesh-1.log`...);
/// - JSesh's own loggers are at `INFO`, the others (Swing, AWT...) at `WARNING`;
/// - the levels can be changed without recompiling, either with the system
///   property `jsesh.log.level` (`FINE`, or `jhd.applicationframework.app=FINEST,jsesh=FINE`),
///   or with a `logging.properties` file placed in the log directory;
/// - uncaught exceptions and everything written to `System.err` (old
///   `printStackTrace()` calls included) also go to the log.
///
/// If the log directory can't be used, JSesh starts anyway, logging to the
/// console only.
public final class JSeshLogging {

    /// System property which overrides the log levels.
    public static final String LEVEL_PROPERTY = "jsesh.log.level";

    /// Name of the optional configuration file, in the log directory.
    public static final String CONFIGURATION_FILE_NAME = "logging.properties";

    /// Packages whose loggers are at `INFO` by default.
    private static final String[] OWN_PACKAGES = {
        "jsesh", "jhd.applicationframework", "org.qenherkhopeshef"
    };

    private static final int FILE_SIZE_LIMIT = 1_000_000;
    private static final int FILE_COUNT = 5;

    /// Kept to avoid the garbage collection of the configured loggers
    /// (`java.util.logging` only keeps weak references to them).
    private static final Logger[] CONFIGURED_LOGGERS = new Logger[OWN_PACKAGES.length];

    /// Same, for the loggers named in [#LEVEL_PROPERTY].
    private static final List<Logger> EXTRA_LOGGERS = new ArrayList<>();

    private static Path logDirectory;

    private JSeshLogging() {
    }

    /// Configures the logging system. Should be called once, before anything else.
    public static synchronized void configure() {
        Path directory = defaultLogDirectory();
        LogManager logManager = LogManager.getLogManager();
        Path configurationFile = directory.resolve(CONFIGURATION_FILE_NAME);
        boolean userConfiguration = false;
        if (Files.isReadable(configurationFile)) {
            try (InputStream in = Files.newInputStream(configurationFile)) {
                logManager.readConfiguration(in);
                userConfiguration = true;
            } catch (IOException | SecurityException e) {
                // We'll use our default levels.
            }
        }
        Logger root = Logger.getLogger("");
        // The default console handler prints at INFO; keep it, with our format.
        Formatter formatter = new OneLineFormatter();
        for (Handler h : root.getHandlers()) {
            if (h instanceof ConsoleHandler) {
                h.setFormatter(formatter);
                h.setLevel(Level.ALL);
            }
        }
        if (!userConfiguration) {
            root.setLevel(Level.WARNING);
            for (int i = 0; i < OWN_PACKAGES.length; i++) {
                CONFIGURED_LOGGERS[i] = Logger.getLogger(OWN_PACKAGES[i]);
                CONFIGURED_LOGGERS[i].setLevel(Level.INFO);
            }
        }
        applyLevelProperty(System.getProperty(LEVEL_PROPERTY));

        String fileProblem = null;
        try {
            Files.createDirectories(directory);
            FileHandler fileHandler = new FileHandler(
                    directory.resolve("jsesh-%g.log").toString(),
                    FILE_SIZE_LIMIT, FILE_COUNT, false);
            fileHandler.setEncoding("UTF-8");
            fileHandler.setFormatter(formatter);
            fileHandler.setLevel(Level.ALL);
            root.addHandler(fileHandler);
            logDirectory = directory;
        } catch (IOException | SecurityException e) {
            fileProblem = e.toString();
        }

        Thread.setDefaultUncaughtExceptionHandler((thread, e)
                -> Logger.getLogger("jsesh.uncaught").log(Level.SEVERE,
                        "Uncaught exception in thread " + thread.getName(), e));
        System.setErr(new PrintStream(
                new LoggingOutputStream(System.err, Logger.getLogger("stderr"), Level.WARNING),
                true));

        logSessionHeader(fileProblem);
    }

    /// The directory where the log files are written, or `null` if no file is
    /// written.
    public static synchronized Path getLogDirectory() {
        return logDirectory;
    }

    /// The default log directory for this platform.
    static Path defaultLogDirectory() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ENGLISH);
        Path home = Path.of(System.getProperty("user.home"));
        if (os.startsWith("mac")) {
            return home.resolve("Library").resolve("Logs").resolve("JSesh");
        } else if (os.startsWith("win")) {
            String localAppData = System.getenv("LOCALAPPDATA");
            Path base = localAppData != null ? Path.of(localAppData)
                    : home.resolve("AppData").resolve("Local");
            return base.resolve("JSesh").resolve("logs");
        } else {
            String state = System.getenv("XDG_STATE_HOME");
            Path base = (state != null && !state.isBlank()) ? Path.of(state)
                    : home.resolve(".local").resolve("state");
            return base.resolve("jsesh").resolve("logs");
        }
    }

    /// Applies the value of [#LEVEL_PROPERTY]: either a single level, which
    /// applies to JSesh's own loggers, or a comma-separated list of
    /// `logger=LEVEL`.
    static void applyLevelProperty(String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        for (String part : value.split(",")) {
            String item = part.trim();
            if (item.isEmpty()) {
                continue;
            }
            try {
                int eq = item.indexOf('=');
                if (eq < 0) {
                    Level level = Level.parse(item.toUpperCase(Locale.ENGLISH));
                    for (int i = 0; i < OWN_PACKAGES.length; i++) {
                        CONFIGURED_LOGGERS[i] = Logger.getLogger(OWN_PACKAGES[i]);
                        CONFIGURED_LOGGERS[i].setLevel(level);
                    }
                } else {
                    String name = item.substring(0, eq).trim();
                    Level level = Level.parse(item.substring(eq + 1).trim().toUpperCase(Locale.ENGLISH));
                    Logger.getLogger(name).setLevel(level);
                    // Keep a strong reference.
                    EXTRA_LOGGERS.add(Logger.getLogger(name));
                }
            } catch (IllegalArgumentException e) {
                Logger.getLogger(JSeshLogging.class.getName())
                        .warning(() -> "Ignoring wrong log level specification: " + item);
            }
        }
    }

    private static void logSessionHeader(String fileProblem) {
        Logger logger = Logger.getLogger(JSeshLogging.class.getName());
        logger.info(() -> "JSesh session started, " + ZonedDateTime.now()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        logger.info(() -> "JSesh version: " + jsesh.Version.getVersion());
        logger.info(() -> "Java: " + System.getProperty("java.version") + " ("
                + System.getProperty("java.vendor") + ", "
                + System.getProperty("java.vm.name") + ")");
        logger.info(() -> "OS: " + System.getProperty("os.name") + " "
                + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
        logger.info(() -> "Locale: " + Locale.getDefault());
        if (fileProblem == null) {
            logger.info(() -> "Log directory: " + logDirectory);
        } else {
            logger.warning("No log file (" + fileProblem + "), logging to the console only");
        }
    }

    /// One line per record: date, level, thread, logger, message; then the
    /// stack trace, if any.
    static final class OneLineFormatter extends Formatter {
        private static final DateTimeFormatter DATE
                = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

        @Override
        public String format(LogRecord r) {
            StringBuilder b = new StringBuilder(160);
            b.append(DATE.format(r.getInstant().atZone(java.time.ZoneId.systemDefault())))
                    .append(' ').append(String.format("%-7s", r.getLevel().getName()))
                    .append(" [").append(threadName(r)).append("] ")
                    .append(shortName(r.getLoggerName()))
                    .append(" - ").append(formatMessage(r))
                    .append(System.lineSeparator());
            if (r.getThrown() != null) {
                java.io.StringWriter sw = new java.io.StringWriter();
                r.getThrown().printStackTrace(new java.io.PrintWriter(sw));
                b.append(sw);
            }
            return b.toString();
        }

        private static String threadName(LogRecord r) {
            if (r.getLongThreadID() == Thread.currentThread().threadId()) {
                return Thread.currentThread().getName();
            }
            return "thread-" + r.getLongThreadID();
        }

        /// `jhd.applicationframework.app.AbstractView` → `j.a.app.AbstractView`.
        static String shortName(String name) {
            if (name == null || name.isEmpty()) {
                return "root";
            }
            String[] parts = name.split("\\.");
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    b.append('.');
                }
                if (i < parts.length - 2 && !parts[i].isEmpty()) {
                    b.append(parts[i].charAt(0));
                } else {
                    b.append(parts[i]);
                }
            }
            return b.toString();
        }
    }
}
