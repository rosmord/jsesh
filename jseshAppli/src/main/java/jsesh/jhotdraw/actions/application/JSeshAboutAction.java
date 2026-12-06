package jsesh.jhotdraw.actions.application;

import java.awt.Component;
import java.awt.event.ActionEvent;

import jsesh.ui.widgets.about.AboutDisplayer;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.app.AboutAction;

@SuppressWarnings("serial")
public class JSeshAboutAction extends AboutAction {

	
	public JSeshAboutAction(Application app) {
		super(app);
	}

	@Override
	public void actionPerformed(ActionEvent evt) {
		Application app = getApplication();
		Component c = app.getComponent();
		if (c != null && c.getBounds().isEmpty()) {
			c = null;
		}

		AboutDisplayer aboutDisplayer = new AboutDisplayer(c);
		aboutDisplayer.show();

	}
}
