package jsesh.appli.actions.help;

import jsesh.appli.documentview.JSeshView;
import java.awt.Desktop;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.net.URI;

import jsesh.appli.actions.BundleHelper;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.app.AboutAction;

/// Opens the JSesh tutorials web page in the user's browser.
@SuppressWarnings("serial")
public class JSeshTutorialsAction extends AboutAction<JSeshView> {

	public static final String ID = "help.tutorials";

	private static final String TUTORIALS_URL = "https://jsesh.qenherkhopeshef.org/tutorials";

	public JSeshTutorialsAction(Application<JSeshView> app) {
		super(app);
		BundleHelper.getInstance().configureActionNoIcon(this);
	}

	@Override
	public void actionPerformed(ActionEvent evt) {
		if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
			try {
				Desktop.getDesktop().browse(URI.create(TUTORIALS_URL));
			} catch (IOException e) {
				e.printStackTrace();
				throw new RuntimeException(e);
			}
		}
	}
}
