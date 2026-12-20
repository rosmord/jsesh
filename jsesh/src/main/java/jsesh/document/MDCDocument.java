package jsesh.document;

import java.io.File;
import java.io.Reader;

import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.model.constants.Dialect;
import jsesh.model.HieroglyphicText;
import jsesh.parser.MDCSyntaxError;

/**
 * A document containing Manuel de codage text.
 * 
 * A document might be associated with a file, or not. In this case, the file
 * property is null.
 * 
 * @author rosmord
 * 
 */
public class MDCDocument {

	private File file = null;
	private String encoding = "UTF-8";
	private Dialect dialect = Dialect.JSESH;
	private DocumentPreferences documentPreferences = new DocumentPreferences();
	private HieroglyphicTextModel hieroglyphicTextModel = new HieroglyphicTextModel();
	private EmbeddedSignList embeddedSigns = new EmbeddedSignList();
	private EmbeddedPictureList pictures = new EmbeddedPictureList();
	private String formatVersion = null;

	public MDCDocument() {
		hieroglyphicTextModel.setPhilologyIsSign(true);
		// A document has no sign ids until the user asks for them. 
		hieroglyphicTextModel.getSignIds().setPolicy(SignIdManager.Policy.STRIP);
	}

	public MDCDocument(HieroglyphicTextModel hieroglyphicTextModel) {
		this.hieroglyphicTextModel = hieroglyphicTextModel;
	}

	public HieroglyphicTextModel getHieroglyphicTextModel() {
		return hieroglyphicTextModel;
	}

	/// Returns the text of this document.
	public HieroglyphicText getHieroglyphicText() {
		return hieroglyphicTextModel.getHieroglyphicText();
	}

	/// Replaces the text of this document.
	public void setHieroglyphicText(HieroglyphicText text) {
		hieroglyphicTextModel.setHieroglyphicText(text);
	}

	// /**
	//  * Appends items at the end of the current top-level model.
	//  */
	// public void appendTopItems(HieroglyphicText items) {
	// 	hieroglyphicTextModel.insertElementsAt(
	// 			hieroglyphicTextModel.getLastPosition(),
	// 			items.asList());
	// }

	/**
	 * Parses and replaces current content according to the document dialect.
	 */
	public void readHieroglyphicText(Reader reader) throws MDCSyntaxError {
		hieroglyphicTextModel.readHieroglyphicText(reader, dialect);
	}

	public boolean isPhilologyIsSign() {
		return hieroglyphicTextModel.isPhilologyIsSign();
	}

	public void setPhilologyIsSign(boolean philologyIsSign) {
		hieroglyphicTextModel.setPhilologyIsSign(philologyIsSign);
	}

	public File getFile() {
		return file;
	}

	public void setFile(File file) {
		this.file = file;
	}

	public String getEncoding() {
		return encoding;
	}

	public void setEncoding(String encoding) {
		this.encoding = encoding;
	}

	public Dialect getDialect() {
		return dialect;
	}

	public void setDialect(Dialect dialect) {
		this.dialect = dialect;
	}

	public void setHieroglyphicTextModel(
			HieroglyphicTextModel hieroglyphicTextModel) {
		this.hieroglyphicTextModel = hieroglyphicTextModel;
	}

	public DocumentPreferences getDocumentPreferences() {
		return documentPreferences;
	}

	public void setDocumentPreferences(
			DocumentPreferences newDocumentPreferences) {
		if (newDocumentPreferences == null)
			throw new NullPointerException(
					"DocumentPreferences must not be null");
		this.documentPreferences = newDocumentPreferences;
	}

	/// The version of the file format this document was read from (the value
	/// of `JSesh_Info`), or null if it was not read from a file with a header.
	/// It does not change the version written on saving.
	public String getFormatVersion() {
		return formatVersion;
	}

	/// Records the version of the file format this document was read from.
	public void setFormatVersion(String formatVersion) {
		this.formatVersion = formatVersion;
	}

	/// The signs drawn by the user and stored in this document (`sign1`...).
	public EmbeddedSignList getEmbeddedSigns() {
		return embeddedSigns;
	}

	/// Replaces the embedded signs of this document.
	public void setEmbeddedSigns(EmbeddedSignList embeddedSigns) {
		if (embeddedSigns == null)
			throw new NullPointerException("EmbeddedSignList must not be null");
		this.embeddedSigns = embeddedSigns;
	}

	/// The SVG pictures stored in this document (`pic1`...), drawn by
	/// `%picture[ref=pic1,...]`.
	public EmbeddedPictureList getPictures() {
		return pictures;
	}

	/// Replaces the pictures of this document.
	public void setPictures(EmbeddedPictureList pictures) {
		if (pictures == null)
			throw new NullPointerException("EmbeddedPictureList must not be null");
		this.pictures = pictures;
	}

}
