/*
Copyright Serge Rosmorduc
contributor(s) : Serge J. P. Thomas for the fonts
serge.rosmorduc@qenherkhopeshef.org

This software is a computer program whose purpose is to edit ancient egyptian hieroglyphic texts.

This software is governed by the CeCILL license under French law and
abiding by the rules of distribution of free software.  You can  use, 
modify and/ or redistribute the software under the terms of the CeCILL
license as circulated by CEA, CNRS and INRIA at the following URL
"http://www.cecill.info". 

As a counterpart to the access to the source code and  rights to copy,
modify and redistribute granted by the license, users are provided only
with a limited warranty  and the software's author,  the holder of the
economic rights,  and the successive licensors  have only  limited
liability. 

In this respect, the user's attention is drawn to the risks associated
with loading,  using,  modifying and/or developing or reproducing the
software by the user in light of its specific status of free software,
that may mean  that it is complicated to manipulate,  and  that  also
therefore means  that it is reserved for developers  and  experienced
professionals having in-depth computer knowledge. Users are therefore
encouraged to load and test the software's suitability as regards their
requirements in conditions enabling the security of their systems and/or 
data to be ensured and,  more generally, to use and operate it in the 
same conditions as regards security. 

The fact that you are presently reading this means that you have had
knowledge of the CeCILL license and that you accept its terms.
 */
package jsesh.appli;

import java.awt.datatransfer.DataFlavor;

import jsesh.model.HieroglyphicText;
import jsesh.render.context.JSeshRenderContext;
import jsesh.ui.clipboard.MDCClipboardPreferences;
import jsesh.ui.clipboard.MDCModelTransferable;
import jsesh.ui.editor.MDCModelTransferableBroker;

/// The copy/paste broker of the application, shared by all the document views.
///
/// The formats put in the clipboard follow the application's clipboard and RTF
/// preferences, read at copy time, so a change in the preferences applies at once
/// to every window. The style of the copied text comes from the render context the
/// editor passes.
class ApplicationTransferableBroker implements MDCModelTransferableBroker {

    private final JSeshApplicationCore core;

    /// @param core the application core, which holds the preferences.
    ApplicationTransferableBroker(JSeshApplicationCore core) {
        this.core = core;
    }

    @Override
    public MDCModelTransferable buildTransferable(HieroglyphicText top, JSeshRenderContext renderContext) {
        MDCClipboardPreferences prefs = core.getClipboardPreferences();
        // Plain text follows the preferences (MdC or Unicode)...
        return buildTransferable(top, renderContext, prefs.getTransferDataFlavors())
                .withUnicodeText(prefs.isUnicodeText())
                .withUnicodeFormatControls(prefs.isUnicodeFormatControls())
                .withUnicodeApproximations(prefs.isUnicodeApproximations());
    }

    @Override
    public boolean isUnicodeApproximationsWanted() {
        return core.getClipboardPreferences().isUnicodeApproximations();
    }

    @Override
    public MDCModelTransferable buildTransferable(HieroglyphicText top, JSeshRenderContext renderContext,
            DataFlavor[] dataFlavors) {
        return new MDCModelTransferable(dataFlavors, top, core.getCurrentRTFPreferences(), renderContext);
    }
}
