package jsesh.render.draw;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import jsesh.model.Hieroglyph;
import jsesh.model.Modifier;
import jsesh.model.ModifiersList;
import jsesh.model.Picture;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.sharedvocabulary.WordEnding;
import jsesh.signcodes.ManuelDeCodage;

/// The sign annotator used by JSesh's SVG export, configured by
/// [SvgSignAnnotationOptions].
///
/// All attribute names start with [#PREFIX] (`data-jsesh-`).
///
/// ## Built-in annotations
///
/// | attribute | value |
/// |---|---|
/// | `data-jsesh-code` | canonical Gardiner code (`ra` gives `D21`) |
/// | `data-jsesh-sid` | the sign id (`\sid345` gives `345`) |
/// | `data-jsesh-ending` | `word` or `sentence`; absent otherwise |
/// | `data-jsesh-grammar` | `true` for `=n`; absent otherwise |
///
/// With the `zone` option, each zone is a group with the attribute
/// `data-jsesh-zone`, whose value is the zone's options as written in MdC
/// (`layout=columns,dir=rl`; empty for `%zone(...)`). Each picture is then
/// also a group, with the attribute `data-jsesh-picture`, whose value is the
/// reference of the picture (`pic1`).
///
/// Zones and pictures have an id too, shared with the signs' one: with the
/// `sid` option, the group gets `data-jsesh-sid` when the id exists.
///
/// ## Exported modifiers
///
/// The list of exported modifiers is comma-separated. Each entry is either a
/// modifier name (`det`), whose attribute is then `data-jsesh-` + the name in
/// lower case, or `name=attribute` (`?=doubtful`), to choose the attribute
/// name. A modifier without value gives `true`, a modifier with a value gives
/// the value (`\col50` gives `data-jsesh-col="50"`).
///
/// Attribute names (after the prefix) must be made of lower-case ASCII
/// letters, digits and `-`, and start with a letter. The built-in names
/// (`code`, `sid`, `ending`, `grammar`, `zone`, `picture`) are reserved, and two entries can't
/// give the same attribute.
///
/// Only the modifiers kept as such in the model can be exported. The
/// geometric ones (`\R`, `\r`, `\t`, `\s`, `\`, `\50`) are turned into sign
/// properties when the text is read, and are not available.
public final class ConfigurableSignAnnotator implements SignAnnotator {

    /// The prefix of all attribute names.
    public static final String PREFIX = "data-jsesh-";

    /// Names which can't be used for exported modifiers.
    public static final Set<String> RESERVED_NAMES = Set.of("code", "sid", "ending", "grammar", "zone", "picture");

    private static final Pattern VALID_NAME = Pattern.compile("[a-z][a-z0-9-]*");

    private final SvgSignAnnotationOptions options;

    /// modifier name → full attribute name.
    private final Map<String, String> exportedModifiers;

    /// Builds an annotator.
    ///
    /// @param options what to export.
    /// @throws IllegalArgumentException if the list of exported modifiers is
    /// incorrect (the message explains why).
    public ConfigurableSignAnnotator(SvgSignAnnotationOptions options) {
        this.options = options;
        this.exportedModifiers = parseModifierList(options.exportedModifiers());
    }

    /// Checks a list of exported modifiers.
    ///
    /// @param list the list, as in [SvgSignAnnotationOptions#exportedModifiers()].
    /// @return null if the list is correct, else an explanation (in English).
    public static String checkModifierList(String list) {
        try {
            parseModifierList(list);
            return null;
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    private static Map<String, String> parseModifierList(String list) {
        Map<String, String> result = new LinkedHashMap<>();
        Map<String, String> usedAttributes = new LinkedHashMap<>();
        for (String rawEntry : list.split(",")) {
            String entry = rawEntry.strip();
            if (entry.isEmpty()) {
                continue;
            }
            String modifier;
            String attribute;
            int eq = entry.indexOf('=');
            if (eq >= 0) {
                modifier = entry.substring(0, eq).strip();
                attribute = entry.substring(eq + 1).strip();
            } else {
                modifier = entry;
                attribute = entry.toLowerCase(java.util.Locale.ROOT);
            }
            if (modifier.isEmpty()) {
                throw new IllegalArgumentException("missing modifier name in \"" + entry + "\"");
            }
            if (!VALID_NAME.matcher(attribute).matches()) {
                throw new IllegalArgumentException("invalid attribute name \"" + attribute
                        + "\" (lower-case letters, digits and '-' only; use name=attribute)");
            }
            if (RESERVED_NAMES.contains(attribute)) {
                throw new IllegalArgumentException("reserved attribute name \"" + attribute + "\"");
            }
            if (result.containsKey(modifier)) {
                throw new IllegalArgumentException("modifier \"" + modifier + "\" listed twice");
            }
            String previous = usedAttributes.put(attribute, modifier);
            if (previous != null) {
                throw new IllegalArgumentException("modifiers \"" + previous + "\" and \"" + modifier
                        + "\" both give attribute \"" + attribute + "\"");
            }
            result.put(modifier, PREFIX + attribute);
        }
        return Collections.unmodifiableMap(result);
    }

    @Override
    public Map<String, String> annotate(Hieroglyph h) {
        Map<String, String> result = new LinkedHashMap<>();
        ModifiersList modifiers = h.getModifiers();
        if (options.code()) {
            result.put(PREFIX + "code", ManuelDeCodage.getInstance().getCanonicalCode(h.getCode()).code());
        }
        if (options.sid() && modifiers.hasInteger("sid")) {
            result.put(PREFIX + "sid", Integer.toString(modifiers.getIntegerWithDefault("sid", 0)));
        }
        if (options.ending()) {
            if (h.getEndingCode() == WordEnding.WORD_END) {
                result.put(PREFIX + "ending", "word");
            } else if (h.getEndingCode() == WordEnding.SENTENCE_END) {
                result.put(PREFIX + "ending", "sentence");
            }
        }
        if (options.grammar() && h.isGrammar()) {
            result.put(PREFIX + "grammar", "true");
        }
        if (!exportedModifiers.isEmpty()) {
            for (Modifier m : modifiers.asIterable()) {
                String attribute = exportedModifiers.get(m.getName());
                if (attribute != null && !result.containsKey(attribute)) {
                    result.put(attribute, m.getValue() == null ? "true" : m.getValue().toString());
                }
            }
        }
        return Collections.unmodifiableMap(result);
    }

    @Override
    public Map<String, String> annotateZone(Zone zone) {
        if (!options.zone()) {
            return Map.of();
        }
        // A new map for each zone (groups are delimited by map identity).
        Map<String, String> result = new LinkedHashMap<>();
        result.put(PREFIX + "zone", zone.getParameters().toMdcOptions(ZoneContent.isInFreeZone(zone)));
        if (options.sid() && zone.getSid() > 0) {
            result.put(PREFIX + "sid", Integer.toString(zone.getSid()));
        }
        return Collections.unmodifiableMap(result);
    }

    @Override
    public Map<String, String> annotatePicture(Picture picture) {
        if (!options.zone()) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        result.put(PREFIX + "picture", picture.getRef());
        if (options.sid() && picture.getSid() > 0) {
            result.put(PREFIX + "sid", Integer.toString(picture.getSid()));
        }
        return Collections.unmodifiableMap(result);
    }
}
