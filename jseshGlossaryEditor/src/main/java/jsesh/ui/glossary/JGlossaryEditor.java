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

 As a counterpart to the access to the source codeField and  rights to copy,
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
package jsesh.ui.glossary;

import java.awt.BorderLayout;
import java.awt.Component;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.TableColumn;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.glossary.GlossaryManager;
import jsesh.render.draw.MDCIconFactory;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.editor.JMDCField;
import jsesh.ui.editor.JSeshStyleReference;
import jsesh.defaults.HieroglyphResources;
import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.glyphs.fonts.HieroglyphShapeRepositoryChangedEvent;
import jsesh.resources.JSeshMessages;
import jsesh.ui.widgets.renderers.MdCTableCellRenderer;
import jsesh.utils.swing.ExplicitFocusPolicy;
import jsesh.utils.swing.OrientationUtils;
import net.miginfocom.swing.MigLayout;

/**
 * Graphical glossary editor for JSesh.
 * 
 * This class breaks my presenter/view principles, but is short enough to be
 * acceptable.
 * 
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 */
@SuppressWarnings("serial")
public class JGlossaryEditor extends JPanel {

	private static final Logger LOGGER = System.getLogger(JGlossaryEditor.class.getName());

	/// Preferred width of the hieroglyphic field, in pixels.
	private static final int MDC_FIELD_WIDTH = 100;


	private JTextField codeField;
	private JMDCField mdcField;
	private JTable table;
	private JButton okButton;
	private GlossaryTableModel model;
	private MDCIconFactory mdcIconFactory;

	private HieroglyphShapeRepository shapeRepository;

	private ObservableEventListener<HieroglyphShapeRepositoryChangedEvent> shapeRepositoryListener = (
			evt) -> SwingUtilities.invokeLater(() -> repositoryChanged());			

	public JGlossaryEditor(GlossaryManager glossaryManager, JSeshStyle jSeshStyle,
			HieroglyphResources hieroglyphToolKit) {
		this(glossaryManager, new JSeshStyleReference(jSeshStyle), hieroglyphToolKit);
	}

	public JGlossaryEditor(GlossaryManager glossaryManager, JSeshStyleReference styleRef,
			HieroglyphResources hieroglyphResources) {
		this(glossaryManager, styleRef, hieroglyphResources,
				new MDCIconFactory(hieroglyphResources.hieroglyphShapeRepository()));
	}

	/// Constructor with an icon factory provided by the caller (e.g. one set
	/// to the icon height of a scaled interface).
	///
	/// @param mdcIconFactory the factory for the icons of the MdC column; it
	///        should draw with the shapes of `hieroglyphResources`.
	public JGlossaryEditor(GlossaryManager glossaryManager, JSeshStyleReference styleRef,
			HieroglyphResources hieroglyphResources, MDCIconFactory mdcIconFactory) {
		model = new GlossaryTableModel(glossaryManager);
		codeField = new JTextField(10);
		mdcField = new JMDCField(MDC_FIELD_WIDTH, styleRef, hieroglyphResources);

		table = new JTable(model);
		table.setTableHeader(null);
		this.shapeRepository = hieroglyphResources.hieroglyphShapeRepository();

		this.mdcIconFactory = mdcIconFactory;

		// table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
		fixTable();

		okButton = new JButton(JSeshMessages.getString("JGlossaryEditor.add.label"));
		okButton.addActionListener(e -> addEntry());
		prepareLayout();
	}

	

	private void fixTable() {
		table.getColumnModel().getColumn(1)
				.setCellRenderer(new MdCTableCellRenderer(mdcIconFactory));
		JRemoveButtonCell removeButton = new JRemoveButtonCell(model);
		table.getColumnModel().getColumn(2).setCellRenderer(removeButton);
		table.getColumnModel().getColumn(2).setCellEditor(removeButton);

		// Pin the column to a fixed width (min == pref == max) so Swing's
		// proportional column resizing can never shrink it below the
		// button's own preferred width and clip its label.
		int removeColumnWidth = 16 + (int) JRemoveButtonCell.getMaxWidth();
		TableColumn removeColumn = table.getColumnModel().getColumn(2);
		removeColumn.setMinWidth(removeColumnWidth);
		removeColumn.setMaxWidth(removeColumnWidth);
		removeColumn.setPreferredWidth(removeColumnWidth);
		table.setRowHeight(34);
	}

	public void addEntry() {
		String code = codeField.getText().replaceAll("[^a-zA-Z0-9]", "");
		String mdc = mdcField.getMDCText();
		if ("".equals(mdc) || "".equals(code))
			return;
		model.addEntry(code, mdc);
		codeField.setText("");
		mdcField.clearText();
		fixTable(); // adding corresponds in fact to table reset in the present system.
	}

	private void prepareLayout() {
		setLayout(new MigLayout("insets 8", "[grow 20, fill][grow 50, fill][]", "[][grow, fill]"));

		add(codeField);
		add(wrapWithFieldBorder(mdcField));
		add(okButton, "wrap");

		add(new JScrollPane(table), "span 3, grow, push");

		setFocusCycleRoot(true);
		// The "Add" button comes before the hieroglyphic field on purpose: when
		// "add selection to glossary" is used, the field is already filled, so
		// one types the key, tabs once and validates. When an entry is typed by
		// hand, the order matters less.
		setFocusTraversalPolicy(new ExplicitFocusPolicy(codeField,
				new Component[] { codeField, okButton, mdcField, table }));
		OrientationUtils.fixComponentOrientation(this);
	}

	/**
	 * Wraps a component in a panel styled like a text field, so it reads as
	 * an editable box (JMDCField itself has no border, only a white
	 * background).
	 */
	private JPanel wrapWithFieldBorder(Component component) {
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBorder(UIManager.getBorder("TextField.border"));
		wrapper.setBackground(UIManager.getColor("TextField.background"));
		wrapper.add(component, BorderLayout.CENTER);
		return wrapper;
	}

	public void prepareToAdd(String mdc) {
		mdcField.setMDCText(mdc);
		codeField.requestFocusInWindow();
	}


	@Override
	public void addNotify() {
		super.addNotify();
		LOGGER.log(Level.DEBUG, "Calling addNotify on JGlossaryEditor");
		shapeRepository.addListener(shapeRepositoryListener);

	}

	@Override
	public void removeNotify() {
		LOGGER.log(Level.DEBUG, "Calling removeNotify on JGlossaryEditor");
		shapeRepository.removeListener(shapeRepositoryListener);
		super.removeNotify();
	}
	

	private void repositoryChanged() {
		// Force table redrawing.
		mdcIconFactory.clearCache();
		// Force table redrawing...
		model.fireTableDataChanged();
	};

}
