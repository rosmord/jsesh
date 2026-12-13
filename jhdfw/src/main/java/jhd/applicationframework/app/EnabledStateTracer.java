package jhd.applicationframework.app;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.Optional;

import javax.swing.Timer;

/// Logs the changes of the enabled state of an [Application] or a [View].
///
/// The actions of a view are only enabled if the application **and** the
/// active view are enabled (see
/// [jhd.applicationframework.app.action.AbstractViewAction#setEnabled(boolean)]). Many
/// actions (open, save, print...) disable them while they work, and must
/// enable them again whatever happens. When one of them forgets, the menus
/// stay greyed out. To find which one, each change is logged at `INFO` with the
/// method which caused it, and a watchdog logs a `WARNING`, with the complete
/// stack trace of the call which disabled the object, if it is still disabled
/// after [#WATCHDOG_DELAY_MS] milliseconds.
///
/// One tracer per traced object.
public final class EnabledStateTracer {

    private static final Logger LOGGER = System.getLogger(EnabledStateTracer.class.getName());

    /// Delay after which a disabled object is reported.
    public static final int WATCHDOG_DELAY_MS = 20_000;

    private static final StackWalker WALKER = StackWalker.getInstance();

    private final Object traced;
    private final String kind;
    private Throwable disabledBy;
    private long disabledAt;
    private Timer watchdog;

    /// Creates a tracer.
    /// @param traced the application or view whose state is traced.
    /// @param kind "application" or "view", for the messages.
    public EnabledStateTracer(Object traced, String kind) {
        this.traced = traced;
        this.kind = kind;
    }

    /// To call each time the enabled state of the traced object changes.
    /// @param newValue the new enabled state.
    public void enabledChanged(boolean newValue) {
        String caller = caller();
        if (newValue) {
            if (watchdog != null) {
                watchdog.stop();
                watchdog = null;
            }
            long duration = disabledBy == null ? -1
                    : System.currentTimeMillis() - disabledAt;
            disabledBy = null;
            LOGGER.log(Level.INFO, () -> kind + " " + describe() + " enabled by " + caller
                    + (duration >= 0 ? " (after " + duration + " ms)" : ""));
        } else {
            disabledBy = new Throwable("Disabled here (" + Thread.currentThread().getName() + ")");
            disabledAt = System.currentTimeMillis();
            LOGGER.log(Level.INFO, () -> kind + " " + describe() + " disabled by " + caller);
            if (watchdog != null) {
                watchdog.stop();
            }
            watchdog = new Timer(WATCHDOG_DELAY_MS, e -> stillDisabled());
            watchdog.setRepeats(false);
            watchdog.start();
        }
    }

    private void stillDisabled() {
        watchdog = null;
        if (disabledBy != null) {
            LOGGER.log(Level.WARNING, kind + " " + describe() + " still disabled after "
                    + (System.currentTimeMillis() - disabledAt) / 1000
                    + " s; the menus of the view(s) concerned are greyed out", disabledBy);
        }
    }

    /// Logs a change of the active view of an application.
    /// @param oldValue the previous active view (may be null).
    /// @param newValue the new active view (may be null).
    public static void activeViewChanged(View oldValue, View newValue) {
        if (oldValue == newValue) {
            return;
        }
        String caller = caller();
        LOGGER.log(Level.INFO, () -> "active view: " + describe(oldValue) + " -> "
                + describe(newValue) + " (by " + caller + ")");
    }

    private String describe() {
        if (traced instanceof View v) {
            return describe(v);
        }
        return traced.getClass().getSimpleName();
    }

    /// A short description of a view, for the log.
    /// @param view a view, or null.
    /// @return its title, id and URI.
    public static String describe(View view) {
        if (view == null) {
            return "none";
        }
        StringBuilder b = new StringBuilder();
        b.append('"').append(view.getTitle()).append('"');
        if (view.getMultipleOpenId() > 1) {
            b.append(" #").append(view.getMultipleOpenId());
        }
        b.append(" @").append(Integer.toHexString(System.identityHashCode(view)));
        if (view.getURI() != null) {
            b.append(" (").append(view.getURI()).append(')');
        }
        return b.toString();
    }

    /// The first method in the stack which is neither a `setEnabled` /
    /// `setActiveView` method nor a method of this class.
    private static String caller() {
        Optional<StackWalker.StackFrame> frame = WALKER.walk(s -> s
                .filter(f -> !f.getClassName().equals(EnabledStateTracer.class.getName()))
                .filter(f -> !f.getMethodName().equals("setEnabled")
                        && !f.getMethodName().equals("setActiveView"))
                .findFirst());
        return frame.map(f -> {
            String cn = f.getClassName();
            return cn.substring(cn.lastIndexOf('.') + 1) + "." + f.getMethodName()
                    + ":" + f.getLineNumber();
        }).orElse("?");
    }
}
