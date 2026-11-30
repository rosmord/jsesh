/*
 * Created on 5 juil. 2005 by rosmord
 *
 * TODO document the file ExportData.java
 * 
 * This file is distributed along the GNU Lesser Public License (LGPL)
 * author : rosmord
 */
package jsesh.ui.export.generic;


import jsesh.document.caret.MDCCaret;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.model.MDCPosition;
import jsesh.model.HieroglyphicText;
import jsesh.render.context.JSeshRenderContext;

/**
 * Data needed for text exportation.
 * 
 * Note that there is currently a small logical bug. It should be possible to state that we are not interested in a range of text.
 * @author rosmord
 */
public class ExportData {
	private JSeshRenderContext renderContext;

	private HieroglyphicText topItemList;

	private MDCPosition start;

	private MDCPosition end;

	private double scale;

	/**
	 * Select export between two positions.
	 * @param renderContext the drawing specifications.
	 * @param start beginning of the zone to export in data
	 * @param end  end of the zone to export in data
	 * @param data data to export (partially)
	 * @param scale scaling information.
	 */
	public ExportData(JSeshRenderContext renderContext,
			MDCPosition start, MDCPosition end, HieroglyphicText data, double scale) {
		super();
		init(renderContext, start, end, data, scale);

	}

	/**
	 * Data needed to draw a text
	 * @param drawingSpecifications
	 * @param caret
	 * @param text the text, as a list of cadrats.
	 * @param scale the export scale. scale 1 means that a cadrat is 18 point high.
	 */
	public ExportData(JSeshRenderContext renderContext,
			MDCCaret caret, HieroglyphicText text, double scale) {	
		MDCPosition start;
		MDCPosition end;
		if (caret.getMark() == null) {
			start= new MDCPosition(0);
			end= text.getLastPosition();
		} else {
			// Only top items can be exported: ends inside a top item (a zone,
			// a cartouche...) are rounded outwards, so the item is exported.
			start = caret.getMinPosition();
			end = caret.getMaxPosition();
		}
		init(renderContext, start, end, text, scale);
	}
	
	private void init(JSeshRenderContext renderContext, MDCPosition start, MDCPosition end, HieroglyphicText data, double scale) {
		this.renderContext = renderContext;
		this.topItemList = data;
		this.scale = scale;

		if (start.compareTo(end) > 0) {
			this.start = end;
			this.end = start;
		} else {
			this.start = start;
			this.end = end;
		}
	}


	public JSeshRenderContext getRenderContext() {
		return renderContext;
	}

	public HieroglyphicText getHieroglyphicText() {
		return topItemList;
	}


	/**
	 * @return Returns the scale.
	 */
	public double getScale() {
		return scale;
	}

	/**
	 * @param scale
	 *            The scale to set.
	 */
	public void setScale(double scale) {
		this.scale = scale;
	}

	public MDCPosition getEnd() {
		return end;
	}

	public MDCPosition getStart() {
		return start;
	}

	/**
	 * Returns a MDC representation of exported text.
	 * Used mainly when creating comments included in output files.
	 * @return
	 */
	public String getExportedMdC() {
		MdCModelWriter mdCModelWriter = new MdCModelWriter();
		return mdCModelWriter.toMdC(topItemList, start, end);
	}

}
