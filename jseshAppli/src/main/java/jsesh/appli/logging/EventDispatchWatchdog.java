/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.logging;

import java.awt.EventQueue;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// Writes to the log what JSesh is doing when its user interface freezes.
///
/// # Goal and use
/// 
/// All of Swing runs on a single thread, the *event dispatch thread* (EDT).
/// When it is stuck in a long computation or an endless loop, the windows stop
/// answering, and once the process has been killed, nothing tells where it
/// was. A daemon thread checks the EDT every [#CHECK_PERIOD_MS] ms, and logs a
/// `WARNING` report when:
///
/// - a small task posted on the EDT has waited for more than
///   [#BLOCKED_THRESHOLD_MS] ms: the EDT is *blocked*;
/// - or the EDT has used most of a processor for more than
///   [#BUSY_THRESHOLD_MS] ms while still answering: it is *busy*, typically
///   with a storm of events which post one another.
///
/// The report gives the stack trace of the EDT, the threads which used the
/// most processor time during the last period (with their own stack traces),
/// the deadlocked threads if any, and the memory use and the activity of the
/// garbage collector since the problem began (a memory leak ends up with a
/// collector which runs all the time, on all processors).
///
/// While the problem lasts, the report is repeated at growing intervals
/// ([#FIRST_REPEAT_MS] ms, then twice as long each time), so that successive
/// stack traces show where a loop spends its time, without filling the log.
/// When the EDT is back to normal, an `INFO` message gives the duration of the
/// freeze.
///
/// The file handler of [JSeshLogging] flushes each message: the reports
/// survive if the process has to be killed.
/// 
/// # Implementation Details
///
/// ## Start
///
/// [#start()] is called once, by `jsesh.appli.Main`. It launches a daemon
/// thread, "JSesh EDT watchdog", which doesn't prevent the JVM from stopping.
/// Its first ping starts AWT, hence the system properties which must be set
/// before (theme, interface scale...) should already be set.
///
/// ## The watch loop
///
/// Every [#CHECK_PERIOD_MS] ms, `check()`:
///
/// 1. **pings the EDT**: if no ping is pending, it posts `pong()` with
///    [EventQueue#invokeLater(Runnable)] and notes the time. When the EDT runs
///    `pong()`, it clears the pending flag, and records the current thread as
///    the EDT (AWT may replace this thread after an uncaught exception, so the
///    value is kept up to date);
/// 2. **samples the processor time** of each thread with the [ThreadMXBean],
///    and computes what each one used since the previous check;
/// 3. **diagnoses** the EDT:
///    - *blocked*: the ping has been pending for more than
///      [#BLOCKED_THRESHOLD_MS] ms. The EDT is stuck in a long computation, a
///      loop, waiting for a lock...
///    - *busy*: the EDT still answers the pings, but it has used at least 80 %
///      of a processor during consecutive periods totalling
///      [#BUSY_THRESHOLD_MS] ms. The interface is still alive, but saturated,
///      typically by events which post one another.
///
/// ## Incidents
///
/// The first abnormal check opens an *incident*. Its start is dated from the
/// unanswered ping, or from the beginning of the busy periods, and the
/// garbage collector counters are noted at this point. A report is written at
/// once, then repeated after [#FIRST_REPEAT_MS] ms, the delay doubling each
/// time, up to 10 minutes. When the EDT is back to normal, the `INFO` message
/// gives the duration of the freeze and the number of reports.
///
/// A report contains the stack of the EDT (at most 150 frames), the four
/// threads which used the most processor time during the last period, if they
/// used more than 20 % of a processor (with their stacks, 40 frames), the
/// deadlocked threads ([ThreadMXBean#findDeadlockedThreads()]), and the memory
/// and garbage collector figures.
///
/// ## Remarks
///
/// - If the JVM can't measure the processor time per thread, *busy* EDTs are
///   not detected; only *blocked* ones are. The reports say so.
/// - A modal dialog doesn't trigger a report: it runs a secondary event loop,
///   so `pong()` is still executed.
/// - On the other hand, a legitimately long operation run on the EDT (a large
///   export, for instance) will be reported. This is intended: such code should
///   be moved off the EDT anyway.
/// - The package-private constructor takes the delays as parameters, so that
///   tests can use short ones.
public final class EventDispatchWatchdog {

    private static final Logger LOGGER = System.getLogger(EventDispatchWatchdog.class.getName());

    /// Interval between two checks.
    public static final long CHECK_PERIOD_MS = 1_000;

    /// Delay after which an EDT which doesn't answer is reported.
    public static final long BLOCKED_THRESHOLD_MS = 5_000;

    /// Duration after which a busy EDT is reported.
    public static final long BUSY_THRESHOLD_MS = 10_000;

    /// Delay between the first and the second report of the same freeze.
    public static final long FIRST_REPEAT_MS = 10_000;

    /// Longest delay between two reports of the same freeze.
    private static final long MAX_REPEAT_MS = 10 * 60_000;

    /// Share of a processor above which the EDT counts as busy during a period.
    private static final double BUSY_CPU_SHARE = 0.8;

    /// Share of a processor above which a thread is described in a report.
    private static final double REPORTED_CPU_SHARE = 0.2;

    /// Number of busiest threads described in a report.
    private static final int BUSY_THREADS_REPORTED = 4;

    private static final int MAX_EDT_FRAMES = 150;
    private static final int MAX_OTHER_FRAMES = 40;
    private static final long NANOS_PER_MS = 1_000_000;

    private static Thread watchThread;

    private final long checkPeriodMs;
    private final long blockedThresholdMs;
    private final long busyThresholdMs;
    private final long firstRepeatMs;

    private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();
    private final boolean cpuTimeAvailable;
    private Map<Long, Long> previousCpuTimes = new HashMap<>();
    private long previousCheck;

    /// The EDT, as seen by the last answered ping (AWT replaces it after an
    /// uncaught exception).
    private volatile Thread edt;
    private volatile boolean pingPending;
    private long pingPostedAt;

    /// Number of consecutive periods during which the EDT was busy.
    private int busyPeriods;
    /// Start of the current freeze (`System.nanoTime()`), or 0 if none.
    private long incidentStart;
    private long nextReport;
    private long repeatDelayMs;
    private int reportCount;
    private long gcCountAtStart;
    private long gcTimeAtStart;

    EventDispatchWatchdog(long checkPeriodMs, long blockedThresholdMs, long busyThresholdMs,
            long firstRepeatMs) {
        this.checkPeriodMs = checkPeriodMs;
        this.blockedThresholdMs = blockedThresholdMs;
        this.busyThresholdMs = busyThresholdMs;
        this.firstRepeatMs = firstRepeatMs;
        this.cpuTimeAvailable = enableCpuTime(threads);
    }

    /// Starts the watchdog of the application, once.
    ///
    /// The first check starts AWT: call this only after the system properties
    /// which must be set before (theme, interface scale...).
    public static synchronized void start() {
        if (watchThread == null) {
            EventDispatchWatchdog watchdog = new EventDispatchWatchdog(CHECK_PERIOD_MS,
                    BLOCKED_THRESHOLD_MS, BUSY_THRESHOLD_MS, FIRST_REPEAT_MS);
            watchThread = watchdog.startThread();
        }
    }

    Thread startThread() {
        Thread thread = new Thread(this::watch, "JSesh EDT watchdog");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static boolean enableCpuTime(ThreadMXBean threads) {
        try {
            if (threads.isThreadCpuTimeSupported() && !threads.isThreadCpuTimeEnabled()) {
                threads.setThreadCpuTimeEnabled(true);
            }
            return threads.isThreadCpuTimeSupported() && threads.isThreadCpuTimeEnabled();
        } catch (UnsupportedOperationException | SecurityException e) {
            return false;
        }
    }

    private void watch() {
        previousCheck = System.nanoTime();
        sampleCpuTimes();
        while (true) {
            try {
                Thread.sleep(checkPeriodMs);
            } catch (InterruptedException e) {
                return;
            }
            try {
                check();
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "EDT watchdog stopped", e);
                return;
            }
        }
    }

    private void check() {
        long now = System.nanoTime();
        long period = now - previousCheck;
        previousCheck = now;
        Map<Long, Long> cpuUsed = sampleCpuTimes();
        Thread currentEdt = edt;
        long edtCpu = currentEdt == null ? 0 : cpuUsed.getOrDefault(currentEdt.threadId(), 0L);
        busyPeriods = edtCpu >= BUSY_CPU_SHARE * period ? busyPeriods + 1 : 0;

        boolean blocked = pingPending && now - pingPostedAt >= blockedThresholdMs * NANOS_PER_MS;
        boolean busy = busyPeriods * checkPeriodMs >= busyThresholdMs;
        if (blocked || busy) {
            if (incidentStart == 0) {
                incidentStart = blocked ? pingPostedAt : now - busyPeriods * checkPeriodMs * NANOS_PER_MS;
                nextReport = now;
                repeatDelayMs = firstRepeatMs;
                reportCount = 0;
                gcCountAtStart = gcCount();
                gcTimeAtStart = gcTime();
            }
            if (now - nextReport >= 0) {
                report(blocked, now, period, cpuUsed);
                nextReport = now + repeatDelayMs * NANOS_PER_MS;
                repeatDelayMs = Math.min(2 * repeatDelayMs, MAX_REPEAT_MS);
            }
        } else if (incidentStart != 0) {
            long duration = (now - incidentStart) / NANOS_PER_MS;
            int reports = reportCount;
            LOGGER.log(Level.INFO, () -> "The event dispatch thread is back to normal, after about "
                    + duration + " ms (" + reports + " report(s))");
            incidentStart = 0;
        }
        if (!pingPending) {
            pingPending = true;
            pingPostedAt = now;
            EventQueue.invokeLater(this::pong);
        }
    }

    /// Runs on the EDT.
    private void pong() {
        edt = Thread.currentThread();
        pingPending = false;
    }

    /// @return the processor time used by each thread since the previous call, in ns.
    private Map<Long, Long> sampleCpuTimes() {
        Map<Long, Long> used = new HashMap<>();
        if (!cpuTimeAvailable) {
            return used;
        }
        Map<Long, Long> current = new HashMap<>();
        for (long id : threads.getAllThreadIds()) {
            long time = threads.getThreadCpuTime(id);
            if (time >= 0) {
                current.put(id, time);
                Long before = previousCpuTimes.get(id);
                if (before != null) {
                    used.put(id, time - before);
                }
            }
        }
        previousCpuTimes = current;
        return used;
    }

    private void report(boolean blocked, long now, long period, Map<Long, Long> cpuUsed) {
        reportCount++;
        Thread currentEdt = edt;
        StringBuilder b = new StringBuilder(8_000);
        b.append(blocked ? "The event dispatch thread has not answered for "
                : "The event dispatch thread has been busy for ")
                .append((now - incidentStart) / NANOS_PER_MS).append(" ms (report ")
                .append(reportCount).append(')');
        if (currentEdt == null) {
            b.append("\n  The event dispatch thread is not known yet");
        } else {
            appendStack(b, "Event dispatch thread " + currentEdt.getName() + " (" + currentEdt.getState() + ")",
                    currentEdt.getStackTrace(), MAX_EDT_FRAMES);
        }
        appendBusyThreads(b, period, cpuUsed, currentEdt);
        appendDeadlocks(b);
        appendMemory(b);
        LOGGER.log(Level.WARNING, b.toString());
    }

    private void appendBusyThreads(StringBuilder b, long period, Map<Long, Long> cpuUsed, Thread currentEdt) {
        if (!cpuTimeAvailable) {
            b.append("\n  Processor time per thread: not available");
            return;
        }
        List<Map.Entry<Long, Long>> sorted = new ArrayList<>(cpuUsed.entrySet());
        sorted.sort(Map.Entry.<Long, Long>comparingByValue().reversed());
        b.append("\n  Busiest threads during the last ").append(period / NANOS_PER_MS).append(" ms:");
        int reported = 0;
        for (Map.Entry<Long, Long> e : sorted) {
            if (reported >= BUSY_THREADS_REPORTED || e.getValue() < REPORTED_CPU_SHARE * period) {
                break;
            }
            ThreadInfo info = threads.getThreadInfo(e.getKey(), MAX_OTHER_FRAMES);
            if (info == null) {
                continue;
            }
            reported++;
            String title = info.getThreadName() + " (" + info.getThreadState() + ", "
                    + Math.round(100.0 * e.getValue() / period) + " % of a processor)";
            if (currentEdt != null && e.getKey() == currentEdt.threadId()) {
                b.append("\n  ").append(title).append(": the event dispatch thread, see above");
            } else {
                appendStack(b, title, info.getStackTrace(), MAX_OTHER_FRAMES);
            }
        }
        if (reported == 0) {
            b.append(" none above ").append(Math.round(100 * REPORTED_CPU_SHARE)).append(" % of a processor");
        }
    }

    private void appendDeadlocks(StringBuilder b) {
        long[] ids = threads.findDeadlockedThreads();
        if (ids != null) {
            b.append("\n  Deadlocked threads:");
            for (ThreadInfo info : threads.getThreadInfo(ids, true, true)) {
                if (info != null) {
                    b.append("\n  ").append(info.toString().strip().replace("\n", "\n  "));
                }
            }
        }
    }

    private void appendMemory(StringBuilder b) {
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        b.append("\n  Memory: ").append(used >> 20).append(" MB used, maximum ")
                .append(runtime.maxMemory() >> 20).append(" MB; garbage collector since the freeze began: ")
                .append(gcCount() - gcCountAtStart).append(" collection(s), ")
                .append(gcTime() - gcTimeAtStart).append(" ms");
    }

    private static long gcCount() {
        long count = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            count += Math.max(0, gc.getCollectionCount());
        }
        return count;
    }

    private static long gcTime() {
        long time = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            time += Math.max(0, gc.getCollectionTime());
        }
        return time;
    }

    private static void appendStack(StringBuilder b, String title, StackTraceElement[] stack, int maxFrames) {
        b.append("\n  ").append(title).append(':');
        int n = Math.min(stack.length, maxFrames);
        for (int i = 0; i < n; i++) {
            b.append("\n      at ").append(stack[i]);
        }
        if (stack.length > n) {
            b.append("\n      ... ").append(stack.length - n).append(" more");
        }
    }
}
