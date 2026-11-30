package jsesh.model.unicode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import jsesh.signcodes.ManuelDeCodage;

/// Link between MdC codes and Unicode codes.
///
/// The class deals only with the sign codes, and is very basic, so that it can
/// be used without the JSesh library if needed.
///
/// Two kinds of equivalences are known:
///
/// - **exact** ones, from our curated table (`mdc2unicode.txt`) and from the
///   conversions M.-J. Nederhof considers confirmed (`namemdc.csv`);
/// - **approximate** ones, where Nederhof maps a JSesh sign which has no
///   Unicode character of its own onto the nearest one (for instance `A1B`, a
///   linear `A1`, onto `A1` itself).
///
/// The methods with no `includeApproximations` parameter only use the exact
/// equivalences.
///
/// @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
public enum MdcUnicodeTable {
    INSTANCE;

    /// The status of an entry of `namemdc.csv`, as written in `namemdc-status.csv`.
    private enum Status {
        CONFIRMED, APPROXIMATE, COMPOSITE, UNKNOWN
    }

    private final HashMap<String, String> exactMap = new HashMap<>();

    /// The approximate equivalences. A code is never in both maps.
    private final HashMap<String, String> approximateMap = new HashMap<>();

    /// Number of exact entries which come from `namemdc.csv` only.
    private int supplementaryCount = 0;

    private MdcUnicodeTable() {
        loadMainTable();
        loadSupplementaryTable(loadStatus());
    }

    /// Loads `mdc2unicode.txt`, our curated table. It has priority over the
    /// supplementary table.
    private void loadMainTable() {
        try (InputStream in = this.getClass().getResourceAsStream("mdc2unicode.txt");
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) {
                l = l.trim();
                if (l.isEmpty() || l.startsWith("#")) {
                    continue;
                }
                String[] fields = l.split("\t");
                int unicode = Integer.parseInt(fields[2].substring(2), 16);
                exactMap.put(fields[0], Character.toString(unicode));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /// Loads `namemdc-status.csv`, the status of each entry of `namemdc.csv`,
    /// taken from the colours of Nederhof's conversion tables (PDF) by
    /// `00_Documents/tools/extract_nederhof_status.py`.
    private Map<String, Status> loadStatus() {
        HashMap<String, Status> result = new HashMap<>();
        try (InputStream in = this.getClass().getResourceAsStream("namemdc-status.csv");
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) {
                l = l.trim();
                if (l.isEmpty() || l.startsWith("#")) {
                    continue;
                }
                String[] fields = l.split(",");
                result.put(fields[0], Status.valueOf(fields[1].toUpperCase()));
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return result;
    }

    /// Loads `namemdc.csv` (a mapping JSesh code → Unicode string, contributed
    /// by Mark-Jan Nederhof). It covers many more signs than `mdc2unicode.txt`,
    /// including Unicode 16 signs. Entries are added only for codes which the
    /// main table doesn't know about, so the curated choices are never
    /// overridden.
    ///
    /// - confirmed entries are exact equivalences;
    /// - approximate entries, and those whose status is unknown, are approximate
    ///   equivalences;
    /// - compositions (a sign with format controls or a variation selector) are
    ///   ignored. Their layout or rotation should be generated from the model,
    ///   not copied as a fixed string.
    ///
    /// @param status the status of the entries.
    private void loadSupplementaryTable(Map<String, Status> status) {
        try (InputStream in = this.getClass().getResourceAsStream("namemdc.csv");
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) {
                l = l.trim();
                int comma = l.indexOf(',');
                if (comma <= 0 || comma == l.length() - 1) {
                    continue;
                }
                String rawCode = l.substring(0, comma);
                String unicode = l.substring(comma + 1);
                Status s = status.getOrDefault(rawCode, Status.UNKNOWN);
                // Only single signs. The test on the length is a safety net,
                // in case the status file is outdated.
                if (s == Status.COMPOSITE || unicode.codePointCount(0, unicode.length()) != 1) {
                    continue;
                }
                String code = ManuelDeCodage.getInstance().getCanonicalCode(rawCode).code();
                if (exactMap.containsKey(code)) {
                    continue;
                }
                if (s == Status.CONFIRMED) {
                    exactMap.put(code, unicode);
                    approximateMap.remove(code);
                    supplementaryCount++;
                } else {
                    approximateMap.putIfAbsent(code, unicode);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /// Number of signs known exactly only thanks to the supplementary table.
    int getSupplementaryCount() {
        return supplementaryCount;
    }

    /// Number of signs known only approximately.
    int getApproximateCount() {
        return approximateMap.size();
    }

    private String canonical(String signCode) {
        return ManuelDeCodage.getInstance().getCanonicalCode(signCode).code();
    }

    /// Gets the java UTF-16 Unicode string for a given MdC sign, using the exact
    /// equivalences only.
    ///
    /// @param signCode a code in MDC format (Gardiner or phonetic)
    /// @return a Unicode string, or the code itself if the sign has no exact
    /// Unicode equivalent.
    public String getUnicodeFor(String signCode) {
        return getUnicodeFor(signCode, false);
    }

    /// Gets the java UTF-16 Unicode string for a given MdC sign.
    ///
    /// @param signCode a code in MDC format (Gardiner or phonetic)
    /// @param includeApproximations if true, an approximate equivalence is used
    /// when there is no exact one.
    /// @return a Unicode string, or the code itself if the sign has no
    /// (suitable) Unicode equivalent.
    public String getUnicodeFor(String signCode, boolean includeApproximations) {
        String code = canonical(signCode);
        String result = exactMap.get(code);
        if (result == null && includeApproximations) {
            result = approximateMap.get(code);
        }
        return result == null ? signCode : result;
    }

    /// Does this sign have an exact Unicode equivalent?
    ///
    /// @param signCode the MdC code for the sign.
    /// @return true or false.
    public boolean hasUnicode(String signCode) {
        return hasUnicode(signCode, false);
    }

    /// Does this sign have a Unicode equivalent?
    ///
    /// @param signCode the MdC code for the sign.
    /// @param includeApproximations if true, approximate equivalences count.
    /// @return true or false.
    public boolean hasUnicode(String signCode, boolean includeApproximations) {
        String code = canonical(signCode);
        return exactMap.containsKey(code) || (includeApproximations && approximateMap.containsKey(code));
    }

    /// Is the only Unicode equivalent of this sign an approximation?
    ///
    /// @param signCode the MdC code for the sign.
    /// @return true if the sign has an approximate equivalent, and no exact one.
    public boolean isApproximate(String signCode) {
        return approximateMap.containsKey(canonical(signCode));
    }

}
