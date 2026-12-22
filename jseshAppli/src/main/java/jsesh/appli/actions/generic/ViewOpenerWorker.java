package jsesh.appli.actions.generic;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.gui.JSheet;
import jhd.applicationframework.gui.Worker;
import jhd.applicationframework.net.URIUtil;
import jhd.applicationframework.util.ResourceBundleUtil;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.net.URI;

/**
 * Worker Representing the long operation of loading a document in an existing view.
 */
public class ViewOpenerWorker<V extends View> extends Worker<Object> {

    private static final System.Logger LOGGER = System.getLogger(ViewOpenerWorker.class.getName());

    private final URI uri;
    private final V view;
    private final Application<V> app;

    public ViewOpenerWorker(URI uri, V view, Application<V> app) {
        this.uri = uri;
        this.view = view;
        this.app = app;
    }

    @Override
    public Object construct() throws IOException {
        boolean exists = true;
        try {
            exists = new File(uri).exists();
        } catch (IllegalArgumentException e) {
        }
        if (exists) {
            view.read(uri, null);
            return null;
        } else {
            ResourceBundleUtil labels = ResourceBundleUtil
                    .getBundle("jhd.applicationframework.app.Labels");
            throw new IOException(labels.getFormatted(
                    "file.open.fileDoesNotExist.message",
                    URIUtil.getName(uri)));
        }
    }

    @Override
    protected void done(Object value) {
        // A text from the library or from a template is not tied to a file: no URI
        // (so "Save" asks for a name), and it doesn't belong to the recent files.
        boolean bundled = TextLibraryURI.SCHEME.equals(uri.getScheme())
                || TemplateURI.SCHEME.equals(uri.getScheme());
        try {
            view.setURI(bundled ? null : uri);
            view.setEnabled(true);
            Frame w = (Frame) SwingUtilities.getWindowAncestor(view
                    .getComponent());
            if (w != null) {
                w.setExtendedState(w.getExtendedState() & ~Frame.ICONIFIED);
                w.toFront();
            }
            view.getComponent().requestFocus();
            if (!bundled) {
                app.addRecentURI(uri);
            }
        } finally {
            // Whatever happens above, don't leave the view or the whole
            // application (hence all the menus) disabled.
            view.setEnabled(true);
            app.setEnabled(true);
        }
    }

    @Override
    protected void failed(Throwable value) {
        LOGGER.log(System.Logger.Level.ERROR, "Could not open " + uri, value);
        view.setEnabled(true);
        app.setEnabled(true);
        String message = value.getMessage() != null ? value.getMessage() : value.toString();
        ResourceBundleUtil labels = ResourceBundleUtil
                .getBundle("jhd.applicationframework.app.Labels");
        JSheet.showMessageSheet(
                view.getComponent(),
                "<html>"
                        + UIManager.getString("OptionPane.css")
                        + "<b>"
                        + labels.getFormatted(
                        "file.open.couldntOpen.message",
                        URIUtil.getName(uri)) + "</b><p>"
                        + ((message == null) ? "" : message),
                JOptionPane.ERROR_MESSAGE);
    }
}
