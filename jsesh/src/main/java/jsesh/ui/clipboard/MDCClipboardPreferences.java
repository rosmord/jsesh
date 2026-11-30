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
package jsesh.ui.clipboard;

import java.awt.datatransfer.DataFlavor;
import java.util.ArrayList;
import java.util.prefs.Preferences;

import org.qenherkhopeshef.graphics.vectorClipboard.EMFTransferable;
import org.qenherkhopeshef.utils.PlatformDetection;

/**
 * Information about the clipboard (Immutable class).
 * <p>
 * New convention : this class is now immutable. We will use "with" instead of
 * "set" for stuff which looks like setters.
 * 
 * <p>
 * Note : this change is not really interesting here, as clipboard settings made
 * in the "usual" way are not really a problem.
 * <p>
 * To mutate the object, use
 * 
 * <pre>
 * MDCClipboardPreferences pref = new MDCClipboardPreferences();
 * pref = pref.withImageWanted(true);
 * </pre>
 * 
 * or, shorter :
 * 
 * <pre>
 * MDCClipboardPreferences pref = new MDCClipboardPreferences()
 * 		.withImageWanted(true);
 * </pre>
 * 
 * (etc...)
 * 
 * @author rosmord
 */

public class MDCClipboardPreferences {
	private boolean pdfWanted = false;
	private boolean rtfWanted = true;
	private boolean textWanted = true;
	private boolean imageWanted = false;
	private boolean emfWanted = false;
	/** If true, the plain text flavor contains Unicode hieroglyphs instead of MdC code. */
	private boolean unicodeText = false;
	/** If true (and unicodeText is true), Unicode 17 format controls are used. */
	private boolean unicodeFormatControls = false;
	/** If true (and unicodeText is true), approximate Unicode equivalents are used. */
	private boolean unicodeApproximations = false;

	public MDCClipboardPreferences() {
	}

	private MDCClipboardPreferences(MDCClipboardPreferences orig) {
		this.pdfWanted = orig.pdfWanted;
		this.rtfWanted = orig.rtfWanted;
		this.textWanted = orig.textWanted;
		this.imageWanted = orig.imageWanted;
		this.emfWanted = orig.emfWanted;
		this.unicodeText = orig.unicodeText;
		this.unicodeFormatControls = orig.unicodeFormatControls;
		this.unicodeApproximations = orig.unicodeApproximations;
	}

	public boolean isImageWanted() {
		return imageWanted;
	}

	public MDCClipboardPreferences withImageWanted(boolean imageWanted) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.imageWanted = imageWanted;
		return result;
	}

	public boolean isPdfWanted() {
		return pdfWanted;
	}

	public MDCClipboardPreferences withPdfWanted(boolean pdfWanted) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.pdfWanted = pdfWanted;
		return result;
	}

	public boolean isRtfWanted() {
		return rtfWanted;
	}

	public MDCClipboardPreferences withRtfWanted(boolean rtfWanted) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.rtfWanted = rtfWanted;
		return result;
	}

	public boolean isTextWanted() {
		return textWanted;
	}

	public MDCClipboardPreferences withTextWanted(boolean textWanted) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.textWanted = textWanted;
		return result;
	}

	public boolean isEmfWanted() {
		return emfWanted;
	}

	public MDCClipboardPreferences withEmfWanted(boolean emfWanted) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.emfWanted = emfWanted;
		return result;
	}

	/// Is the plain text flavor made of Unicode hieroglyphs (rather than Manuel de Codage code)?
	public boolean isUnicodeText() {
		return unicodeText;
	}

	public MDCClipboardPreferences withUnicodeText(boolean unicodeText) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.unicodeText = unicodeText;
		return result;
	}

	/// Does the Unicode text use the Unicode 17 format controls? Only meaningful if [#isUnicodeText()].
	public boolean isUnicodeFormatControls() {
		return unicodeFormatControls;
	}

	public MDCClipboardPreferences withUnicodeFormatControls(boolean unicodeFormatControls) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.unicodeFormatControls = unicodeFormatControls;
		return result;
	}

	/// Does the Unicode text use approximate equivalents for the signs which have no
	/// Unicode character of their own? See [jsesh.model.unicode.MdcUnicodeTable].
	public boolean isUnicodeApproximations() {
		return unicodeApproximations;
	}

	public MDCClipboardPreferences withUnicodeApproximations(boolean unicodeApproximations) {
		MDCClipboardPreferences result = new MDCClipboardPreferences(this);
		result.unicodeApproximations = unicodeApproximations;
		return result;
	}

	public void saveToPrefs(Preferences prefs) {
		prefs.putBoolean("rtfWanted", rtfWanted);
		prefs.putBoolean("pdfWanted", pdfWanted);
		prefs.putBoolean("imageWanted", imageWanted);
		prefs.putBoolean("textWanted", this.textWanted);
		prefs.putBoolean("emfWanted", this.emfWanted);
		prefs.putBoolean("unicodeText", this.unicodeText);
		prefs.putBoolean("unicodeFormatControls", this.unicodeFormatControls);
		prefs.putBoolean("unicodeApproximations", this.unicodeApproximations);
	}

	public static MDCClipboardPreferences getFromPreferences(Preferences prefs) {
		return new MDCClipboardPreferences()
				.withRtfWanted(prefs.getBoolean("rtfWanted", true))
				.withEmfWanted(prefs.getBoolean("emfWanted", false))
				.withPdfWanted(
						prefs.getBoolean(
								"pdfWanted",
								PlatformDetection.getPlatform() == PlatformDetection.MACOSX))
				.withImageWanted(prefs.getBoolean("imageWanted", false))
				.withTextWanted(prefs.getBoolean("textWanted", false))
				.withUnicodeText(prefs.getBoolean("unicodeText", false))
				.withUnicodeFormatControls(prefs.getBoolean("unicodeFormatControls", false))
				.withUnicodeApproximations(prefs.getBoolean("unicodeApproximations", false));
	}

	/**
	 * Returns the possible data flavours, depending on preferences. 
	 * 
	 * <p>The set of
	 * ALL possible data flavors is currently :  
	 * <ul>
	 * <li>{@link JSeshPasteFlavors#PDFFlavor};
	 * <li>{@link JSeshPasteFlavors#RTFFlavor};
	 * <li>{@link DataFlavor#imageFlavor};
	 * <li>{@link JSeshPasteFlavors#ListOfTopItemsFlavor};
	 * <li>{@link DataFlavor#stringFlavor}.
	 * </ul>
	 *
	 * @param clipboardPreferences
	 * @return
	 */
	public DataFlavor[] getTransferDataFlavors() {
		ArrayList<DataFlavor> list = new ArrayList<>();

		list.add(JSeshPasteFlavors.ListOfTopItemsFlavor);

		if (isPdfWanted()) {
			list.add(JSeshPasteFlavors.PDFFlavor);
		}

		if (isRtfWanted()) {
			list.add(JSeshPasteFlavors.RTFFlavor);
		}

		if (isImageWanted()) {
			list.add(DataFlavor.imageFlavor);
		}

		if (isTextWanted()) {
			list.add(DataFlavor.stringFlavor);
		}

		if (isEmfWanted()) {
			// Direct-to-clipboard Window Copy/paste.
			// note that loading the class EMFTransferable will perform some
			// static magic with SystemFlavorMap
			list.add(EMFTransferable.EMF_FLAVOR);
		}
		return list.toArray(new DataFlavor[list.size()]);
	}
}
