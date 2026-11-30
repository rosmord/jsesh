/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.commands;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/// Finds the [Command]s which match what the user typed in *Find Command…*.
///
/// Each word typed must appear somewhere (in any order, as the start of a word
/// or inside it). Case and accents are ignored, so "creneau" finds "Créneau".
/// The commands come in this order:
///
/// 1. all the words are in the label;
/// 2. they are in the label and the current menu path;
/// 3. some are only in the former menu paths ([MenuHistory]), the keywords or
///    the action id.
///
/// Within each group, the labels which start with the first word come first,
/// then the menu order is kept.
public final class CommandMatcher {

    /// A command found, with the reason it was found.
    ///
    /// @param command    the command.
    /// @param rank       0 (label), 1 (label and path) or 2 (other words).
    /// @param formerPath for rank 2, the former menu path which matched, if any
    ///                   (shown to the user, so that "Text Cartouches" explains
    ///                   why *Insert ▸ Cartouches* is found); otherwise null.
    public record Match(Command command, int rank, String formerPath) {
    }

    private CommandMatcher() {
    }

    /// The commands which match a query, best first. All of them, in menu
    /// order, for an empty query.
    public static List<Match> match(List<Command> commands, String query) {
        String[] words = words(query);
        List<Match> result = new ArrayList<>();
        List<Integer> startsWithFirst = new ArrayList<>();
        for (Command command : commands) {
            Match m = match(command, words);
            if (m != null) {
                result.add(m);
                startsWithFirst.add(words.length > 0 && normalize(command.label()).startsWith(words[0]) ? 0 : 1);
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < result.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.<Integer>comparingInt(i -> result.get(i).rank())
                .thenComparingInt(startsWithFirst::get));
        return order.stream().map(result::get).toList();
    }

    private static Match match(Command command, String[] words) {
        if (words.length == 0) {
            return new Match(command, 0, null);
        }
        String label = normalize(command.label());
        if (containsAll(label, words)) {
            return new Match(command, 0, null);
        }
        String visible = label + " " + normalize(command.location());
        if (containsAll(visible, words)) {
            return new Match(command, 1, null);
        }
        StringBuilder all = new StringBuilder(visible);
        for (String former : command.formerPaths()) {
            all.append(' ').append(normalize(former));
        }
        all.append(' ').append(normalize(command.keywords()));
        if (command.id() != null) {
            all.append(' ').append(normalize(command.id()));
        }
        if (!containsAll(all.toString(), words)) {
            return null;
        }
        String shown = null;
        for (String former : command.formerPaths()) {
            String f = normalize(former);
            if (Arrays.stream(words).anyMatch(w -> !visible.contains(w) && f.contains(w))) {
                shown = former;
                break;
            }
        }
        return new Match(command, 2, shown);
    }

    private static boolean containsAll(String text, String[] words) {
        for (String w : words) {
            if (!text.contains(w)) {
                return false;
            }
        }
        return true;
    }

    /// The words of a query, normalised. The path separators ("▸", ">") are
    /// ignored, so that a path copied from the help page can be typed as is.
    static String[] words(String query) {
        if (query == null) {
            return new String[0];
        }
        return Arrays.stream(normalize(query).split("[\\s▸>/]+"))
                .filter(w -> !w.isEmpty())
                .toArray(String[]::new);
    }

    /// Lower case, without accents, and without the "…" or "..." of the
    /// labels which open a dialog.
    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(s, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "")
                .replace("…", " ")
                .replace("...", " ")
                .toLowerCase(Locale.ROOT);
    }
}
