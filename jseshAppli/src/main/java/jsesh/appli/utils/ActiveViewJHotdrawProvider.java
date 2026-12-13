package jsesh.appli.utils;

import jhd.applicationframework.app.Application;

import jsesh.appli.documentview.JSeshView;
import jsesh.appli.documentview.JSeshViewCore;

/**
 * An active view provider which is in fact the JHotdraw application itself.
 */
public class ActiveViewJHotdrawProvider implements ActiveViewProvider {

    private final Application<JSeshView> application;

    public ActiveViewJHotdrawProvider(Application<JSeshView> application) {
        this.application = application;
    }

    @Override
    public boolean hasActiveView() {
        return application.getActiveView() != null;
    }

    @Override
    public JSeshViewCore activeView() {
        JSeshView view = application.getActiveView();
        return view == null ? null : view.core();
    }

}
