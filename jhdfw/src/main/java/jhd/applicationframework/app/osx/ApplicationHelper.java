package jhd.applicationframework.app.osx;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

public class ApplicationHelper {

	static public <V extends View> V findEmptyView(final Application<V> app) {
		V emptyView = app.getActiveView();
		if (emptyView == null || emptyView.getURI() != null
				|| emptyView.hasUnsavedChanges() || !emptyView.isEnabled()) {
			emptyView = null;
		}
	
		final V view;
		//boolean disposeView;
		if (emptyView == null) {
			view = app.createView();
			app.add(view);
			//disposeView = true;
		} else {
			view = emptyView;
			//disposeView = false;
		}
		return view;
	}

}
