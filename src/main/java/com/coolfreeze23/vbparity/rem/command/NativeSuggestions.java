package com.coolfreeze23.vbparity.rem.command;

import com.coolfreeze23.vbparity.shared.ParityConfig;

/**
 * FIN-SERVER-09 (8). Native {@code SharedSuggestionProvider.matchesSubStr}: the typed text matches the start of the
 * candidate or the text after any {@code .}, {@code _} or {@code /} ({@code MATCH_SPLITTER = anyOf("._/")}). 1.21.1
 * splits only at {@code .} and {@code _}, so "mine" does not find {@code story/mine_stone}. The coremod
 * {@code vbparity_suggestion_matching} makes {@code matchesSubStr} call {@link #matchesSubStr}.
 */
public final class NativeSuggestions {
    private NativeSuggestions() {
    }

    public static boolean matchesSubStr(String input, String substring) {
        return ParityConfig.on(ParityConfig.NATIVE_SUGGESTION_MATCHING) ? nativeMatch(input, substring) : legacyMatch(input, substring);
    }

    /** Native 26.2. */
    public static boolean nativeMatch(String pattern, String input) {
        int index = 0;
        while (!input.startsWith(pattern, index)) {
            int splitter = indexOfSplitter(input, index);
            if (splitter < 0) {
                return false;
            }
            index = splitter + 1;
        }
        return true;
    }

    private static int indexOfSplitter(String input, int from) {
        for (int i = Math.max(from, 0); i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '.' || c == '_' || c == '/') {
                return i;
            }
        }
        return -1;
    }

    /** 1.21.1, unchanged. */
    public static boolean legacyMatch(String input, String substring) {
        for (int k = 0; !substring.startsWith(input, k); k++) {
            int i = substring.indexOf('.', k);
            int j = substring.indexOf('_', k);
            if (Math.max(i, j) < 0) {
                return false;
            }
            if (i >= 0 && j >= 0) {
                k = Math.min(j, i);
            } else {
                k = i >= 0 ? i : j;
            }
        }
        return true;
    }
}
