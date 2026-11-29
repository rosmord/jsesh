package jsesh.jhotdraw.actions.windows;

import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import java.util.function.BooleanSupplier;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.action.ActionUtil;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.utils.AbstractCoreApplicationAction;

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
	public ToggleGlyphPaletteAction(Application app, JFrame palette,
			Runnable onFirstDisplay) {
		super(app);
		BundleHelper.getInstance().configureActionWithIcon(this, appCore().getMdcIconFactory());
		this.palette = palette;
		this.doOnFirstDisplay = onFirstDisplay;
		palette.addWindowListener(new PaletteListener());
	}

	/// When the palette is docked in the inspector: shows it there.
	private BooleanSupplier showDocked;

	/// Sets what the action does when the palette is docked in the inspector
	/// (see `jsesh.jhotdraw.documentview.PaletteDock`).
	///
	/// @param showDocked shows the docked palette, and returns false if the
	///                   palette is not docked or can't be shown.
	public void setShowDocked(BooleanSupplier showDocked) {
		this.showDocked = showDocked;
	}

	public void actionPerformed(ActionEvent e) {
		if (showDocked != null && showDocked.getAsBoolean()) {
			putValue(ActionUtil.SELECTED_KEY, true);
			return;
		}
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
