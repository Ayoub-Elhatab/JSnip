package com.ayoub.jsnip.ui.editor;


import org.fxmisc.richtext.CodeArea;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Regex based Java syntax highlighting.
 */
public final class Highlighter {

    private static final Pattern TOKENS = Pattern.compile(
            "(?<comment>//[^\\n]*|/\\*[\\s\\S]*?\\*/)|(?<string>\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*')"
                    + "|(?<keyword>\\b(?:var|int|long|double|boolean|char|void|new|return|if|else|for|while|switch|case|class|record|enum|interface|import|static|final|public|private|try|catch|throw|true|false|null)\\b)"
                    + "|(?<number>\\b\\d[\\d_.]*[LlFfDd]?\\b)");

    /** Utility class. */
    private Highlighter() {
    }

    /**
     * Keeps an area highlighted as its text changes.
     *
     * @param area the code area
     */
    public static void attach(CodeArea area) {
        area.textProperty().addListener((o, old, text) -> apply(area));
    }

    /**
     * Styles the current text.
     *
     * @param area the code area
     */
    private static void apply(CodeArea area) {
        if (area.getLength() == 0) return;
        area.clearStyle(0, area.getLength());
        var matcher = TOKENS.matcher(area.getText());
        while (matcher.find()) {
            for (String group : List.of("comment", "string", "keyword", "number")) {
                if (matcher.group(group) != null) area.setStyleClass(matcher.start(), matcher.end(), group);
            }
        }
    }
}
