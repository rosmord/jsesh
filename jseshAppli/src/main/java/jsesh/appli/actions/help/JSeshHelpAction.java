package jsesh.appli.actions.help;

import jsesh.appli.documentview.JSeshView;
import java.awt.Desktop;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.net.*;

import jsesh.appli.actions.BundleHelper;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.app.AboutAction;

@SuppressWarnings("serial")
public class JSeshHelpAction extends AboutAction<JSeshView> {

	public static final String ID = "help.documentation";

	public JSeshHelpAction(Application<JSeshView> app) {
		super(app);
		BundleHelper.getInstance().configureActionNoIcon(this);
	}

	@Override
	public void actionPerformed(ActionEvent evt) {
		//Application app = getApplication();
		if (Desktop.isDesktopSupported()) {
			if (Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
				try {
					URI uri= new URI("http://jseshdoc.qenherkhopeshef.org/");
					Desktop.getDesktop().browse(uri);
				} catch (URISyntaxException e) {
					e.printStackTrace();
					throw new RuntimeException(e);					
				} catch (IOException e) {		
					e.printStackTrace();
					throw new RuntimeException(e);					
				}
			}
		}

	}
}
