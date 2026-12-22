package jsesh.appli.actions.windows;

import jsesh.appli.documentview.JSeshView;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.ActionUtil;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.utils.AbstractCoreApplicationAction;

@SuppressWarnings("serial")
public class ToggleGlyphPaletteAction extends AbstractCoreApplicationAction {

	public static final String ID = "windows.toggleGlyphPalette";
	private JFrame palette;
	private Runnable doOnFirstDisplay;

	/**
	 * Create an action to display the hieroglyphic palette. The palette will be
	 * really created on its first display ?
	 * 
	 * @param app
	 * @param palette
	 * @param onFirstDisplay
	 *            (not used currently).
	 */
	public ToggleGlyphPaletteAction(Application<JSeshView> app, JFrame palette,
			Runnable onFirstDisplay) {
		super(app);
		BundleHelper.getInstance().configureActionWithIcon(this, appCore().getMdcIconFactory());
		this.palette = palette;
		this.doOnFirstDisplay = onFirstDisplay;
		palette.addWindowListener(new PaletteListener());
	}

	public void actionPerformed(ActionEvent e) {
		if (doOnFirstDisplay != null) {
			doOnFirstDisplay.run();
			doOnFirstDisplay = null;
		}
		if (palette.isVisible()) {
			palette.setVisible(false);
			putValue(ActionUtil.SELECTED_KEY, false);
		} else {
			palette.setVisible(true);
			putValue(ActionUtil.SELECTED_KEY, true);
		}
	}
	
	public class PaletteListener extends WindowAdapter {
		@Override
		public void windowClosing(WindowEvent e) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					putValue(ActionUtil.SELECTED_KEY, false);
				}
			});
		}
	}

}
