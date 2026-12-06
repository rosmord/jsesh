package jhd.applicationframework.app.osx;

import javax.swing.JFrame;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

/**
 * Interface for mac-like applications, which manage active views.
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 *
 */
public interface ActiveViewAwareApplication<V extends View> extends Application<V> {
	/**
	 * Change the active view.
	 * @param view
	 */
	void setActiveView(V view);
	
	/**
	 * sets menus (and maybe other things) on external dialogs. 
	 * @param dialog
	 */
	void initSecondaryWindow(JFrame dialog);
}
