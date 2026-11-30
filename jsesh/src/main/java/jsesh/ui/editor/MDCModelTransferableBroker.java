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
package jsesh.ui.editor;

import java.awt.datatransfer.DataFlavor;

import jsesh.ui.clipboard.MDCModelTransferable;
import jsesh.model.HieroglyphicText;
import jsesh.render.context.JSeshRenderContext;

/**
 * Interface for objects which can provide transferable for use with the clipboard.
 * <p> Thanks to this, we can:
 * <ul> 
 * <li>either provide a simple, standalone implementation
 * <li>or, use a shared implementation which can allow us to configure the transfer parameter.
 * </ul>
 * Currently, we use this in order to be able to change the copy and paste preferences in an 
 * uniform way through JSesh.
 * @author rosmord
 */
public interface MDCModelTransferableBroker {

	/**
	 * Create a transferable for the given HieroglyphicText
         * <p> The method itself decides on the DataFlavors (i.e. the possible export formats) 
         * to allow. Usually, this will be done by asking some 
         * external authority (e.g. application preferences).
         *
	 * @param top the itemlist to use.
         * @param renderContext the render context to use for rendering the text. Individual flavors may use modified versions of this context.
	 * @return
	 */
	MDCModelTransferable buildTransferable(HieroglyphicText top, JSeshRenderContext renderContext);

        /**
         * Create a transferable object for the given text.
         * @param top the text (as a HieroglyphicText)
         * @param renderContext the render context to use for rendering the text. Individual flavors may use modified versions of this context.
         * @param dataFlavors the export formats we want.
         * @return a transferable.
         */
	MDCModelTransferable buildTransferable(HieroglyphicText top, JSeshRenderContext renderContext,
			DataFlavor[] dataFlavors);

	/// Should "Copy as Unicode" use approximate equivalents for the signs which have
	/// no Unicode character of their own? See [jsesh.model.unicode.MdcUnicodeTable].
	///
	/// @return false by default.
	default boolean isUnicodeApproximationsWanted() {
		return false;
	}

}
