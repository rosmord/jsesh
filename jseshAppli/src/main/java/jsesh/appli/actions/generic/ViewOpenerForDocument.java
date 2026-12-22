package jsesh.appli.actions.generic;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

import java.net.URI;

/**
 * Class in charge of opening a new view for a given document.
 * TODO: make a better OO system out of it, it's lousy.
 * TODO: 2019/03/22 : it's still lousy - and it was buggy too.
 */
public class ViewOpenerForDocument<V extends View> {

    private final Application<V> application;


    public ViewOpenerForDocument(Application<V> application) {
        this.application = application;
    }

    public void openViewFromURI(final V view, final URI uri) {
        application.fixMultipleOpenId(view, uri);
        // Open the file
        view.execute(new ViewOpenerWorker<>(uri, view, application));
    }
}
