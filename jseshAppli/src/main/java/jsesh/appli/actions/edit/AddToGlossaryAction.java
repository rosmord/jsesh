package jsesh.appli.actions.edit;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;

import jsesh.document.SignIdManager;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.model.HieroglyphicText;
import jsesh.render.draw.MDCIconFactory;
import jsesh.ui.glossary.JGlossaryEditor;
import jsesh.ui.glossary.JGlossaryEditorFrame;

/**
 * An action which adds the current selection to the so-called glossary.
 * 
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 */
@SuppressWarnings("serial")
public class AddToGlossaryAction extends AbstractCoreViewAction {
	public static final String ID = "edit.addToGlossary";

	public AddToGlossaryAction(Application<JSeshView> app, JSeshView view, MDCIconFactory mdcIconFactory) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithIcon(this, mdcIconFactory);
	}

	@Override
	public void actionPerformed(ActionEvent evt) {
		viewCore()
				.filter(v -> v.getEditor().hasSelection())
				.ifPresent(v -> {
					MdCModelWriter mdCModelWriter = new MdCModelWriter();
					HieroglyphicText list = v.getEditor().getWorkflow().getSelectionAsHieroglyphicText();
					// A glossary entry is a model, not a quotation: it has no sign ids.
					SignIdManager.strip(list.asList());
					String mdc = mdCModelWriter.toMdC(list);
					JGlossaryEditorFrame editor = appCore().glossaryEditor();
					editor.setVisible(true);
					editor.prepareToAdd(mdc);
				});
	}

}
