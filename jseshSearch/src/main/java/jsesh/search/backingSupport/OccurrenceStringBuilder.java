package jsesh.search.backingSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.model.Hieroglyph;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.HieroglyphicText;
import jsesh.signcodes.CanonicalCode;
import jsesh.signcodes.ManuelDeCodage;

/// Extract a normalised list of couples codes/position, usable for a number of searches.
///
/// Embedded signs get their declared Gardiner equivalent (see
/// [HieroglyphOccurrence#getGardinerEquivalent()]).
public class OccurrenceStringBuilder extends ModelElementDeepAdapter {

	private List<HieroglyphOccurrence> codes;

	private MDCPosition position;

	private final ManuelDeCodage manuelDeCodage;

	/// Embedded sign code → Gardiner equivalent.
	private final Map<String, String> gardinerEquivalents;

	/// Should signs marked `\i` (ignored signs) be left out?
	private final boolean skipIgnoredSigns;

	/// A builder for texts without embedded signs. Ignored signs are skipped.
	public OccurrenceStringBuilder() {
		this(new EmbeddedSignList());
	}

	/// @param embeddedSigns the signs embedded in the document of the text.
	///                      Ignored signs (`\i`) are skipped.
	public OccurrenceStringBuilder(EmbeddedSignList embeddedSigns) {
		this(embeddedSigns, true);
	}

	/// @param embeddedSigns   the signs embedded in the document of the text.
	/// @param skipIgnoredSigns if true, signs marked `\i` are not part of the result.
	public OccurrenceStringBuilder(EmbeddedSignList embeddedSigns, boolean skipIgnoredSigns) {
		this.skipIgnoredSigns = skipIgnoredSigns;
		// Can be a singleton. There is only ONE manuel de codage (it holds only standard codes),
		// and it is costly to build.
		this.manuelDeCodage = ManuelDeCodage.getInstance();
		this.gardinerEquivalents = embeddedSigns.getGardinerEquivalents();
	}

	/// The signs of a text, in document order, including those in zones and
	/// margin notes. The position of a sign is the one before the item which
	/// contains it, in the innermost zone or margin note.
	///
	/// @param list the text.
	/// @return the occurrences.
	public List<HieroglyphOccurrence> analyzeQuadrat(HieroglyphicText list) {
		this.codes = new ArrayList<>();
		ItemSequenceHelper.forEachItem(list, (item, itemPosition) -> {
			this.position = itemPosition;
			item.accept(this);
		});
		return this.codes;
	}

	@Override
	public void visitHieroglyph(Hieroglyph h) {
		if (skipIgnoredSigns && h.getModifiers().getBoolean("i")) {
			return;
		}
		CanonicalCode code = manuelDeCodage.getCanonicalCode(h.getCode());
		String equivalent = gardinerEquivalents.get(h.getCode());
		String canonicalEquivalent = equivalent == null ? null : manuelDeCodage.getCanonicalCode(equivalent).code();
		codes.add(new HieroglyphOccurrence(code.code(), canonicalEquivalent, position));
	}
}
