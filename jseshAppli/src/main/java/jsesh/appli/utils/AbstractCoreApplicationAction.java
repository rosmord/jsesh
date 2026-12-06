package jsesh.appli.utils;

import java.util.Optional;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.AbstractApplicationAction;

import jsesh.appli.JSeshApplicationCore;
import jsesh.appli.JSeshApplicationModel;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.documentview.JSeshViewCore;

/**
 * An extension of AbstractApplicationAction, which is aware of the "core" part of the application.
 */
public abstract class AbstractCoreApplicationAction extends AbstractApplicationAction<JSeshView> {

    protected AbstractCoreApplicationAction(Application<JSeshView> app) {
        super(app);
    }

    protected Optional<JSeshViewCore> activeViewCore() {
        return Optional.ofNullable(getApplication().getActiveView()).map(JSeshView::core);
    }

    public boolean hasActiveView() {
        return getApplication().getActiveView() != null;
    }


    protected JSeshApplicationCore appCore() {
        return ((JSeshApplicationModel) getApplication().getModel()).core();
    }
    
    
}
