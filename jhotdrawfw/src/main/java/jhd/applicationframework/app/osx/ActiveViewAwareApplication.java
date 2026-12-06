package jhd.applicationframework.app.osx;

import javax.swing.JFrame;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

/**
 * Interface for mac-like applications, which manage active views.
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 *
 */
public interface ActiveViewAwareApplication extends Application {
	/**
	 * Change the active view.
	 * @param view
	 */
	void setActiveView(View view);
	
	/**
	 * sets menus (and maybe other things) on external dialogs. 
	 * @param dialog
	 */
	void initSecondaryWindow(JFrame dialog);
}
