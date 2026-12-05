package tourdelost.ui;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

/** Plain text with bold place names, including when revealed one character at a time. */
record MissionCopy(String text, List<MatchResult> places) {
    private static final SimpleAttributeSet BOLD = new SimpleAttributeSet();

    static {
        StyleConstants.setBold(BOLD, true);
    }

    static MissionCopy of(String text, Collection<String> names) {
        if (names.isEmpty()) {
            return new MissionCopy(text, List.of());
        }
        String alternatives = names.stream().distinct()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .map(Pattern::quote).collect(Collectors.joining("|"));
        return new MissionCopy(text, Pattern.compile(alternatives).matcher(text).results().toList());
    }

    void append(JTextPane pane, int start, int end) {
        var document = pane.getStyledDocument();
        try {
            document.insertString(start, text.substring(start, end), SimpleAttributeSet.EMPTY);
        } catch (BadLocationException failure) {
            throw new IllegalStateException("Cannot write mission text", failure);
        }
        for (MatchResult place : places) {
            int from = Math.max(start, place.start());
            int to = Math.min(end, place.end());
            if (to > from) {
                document.setCharacterAttributes(from, to - from, BOLD, false);
            }
        }
    }
}
