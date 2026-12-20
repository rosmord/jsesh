package jsesh.appli.actions.edit;

import java.awt.event.ActionEvent;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.dialogs.ReplaceSignDialog;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.document.caret.MDCCaret;
import jsesh.model.MDCPosition;

/// Replaces all the occurrences of a sign in the document, to fix systematic
/// errors.
@SuppressWarnings("serial")
public class ReplaceSignAction extends AbstractCoreViewAction {

    public static final String ID = "edit.replaceSign";

    public ReplaceSignAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent evt) {
        viewCore().ifPresent(v -> ReplaceSignDialog.ask(v.getEditor(), v.getHieroglyphResources())
                .ifPresent(choice -> {
                    MDCCaret caret = v.getCaret();
                    // The replacement does not change the structure of the text,
                    // so the cursor can go back where it was.
                    MDCPosition position = caret.getInsertExactPosition();
                    int count = v.getEditor().getHieroglyphicTextModel()
                            .replaceSign(choice.sign(), choice.replacement());
                    if (count > 0) {
                        caret.unsetMark();
                        caret.setInsertPosition(position);
                    }
                    BundleHelper labels = BundleHelper.getInstance();
                    String message = count == 0
                            ? labels.getFormatedLabel("edit.replaceSign.none", choice.sign())
                            : labels.getFormatedLabel("edit.replaceSign.done", String.valueOf(count));
                    JOptionPane.showMessageDialog(v.getEditor(), message,
                            labels.getLabel("edit.replaceSign.title"), JOptionPane.INFORMATION_MESSAGE);
                }));
    }
}
