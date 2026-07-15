/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import java.util.regex.Pattern;

/**
 * Package-private utility that converts a subset of Markdown to Tamboui
 * BBCode-style markup (e.g. {@code [bold]text[/bold]}).
 * <p>
 * Conversion rules (applied line-by-line):
 * <ul>
 *   <li>{@code **text**} / {@code __text__} → {@code [bold]text[/bold]}</li>
 *   <li>{@code *text*} / {@code _text_} → {@code [dim]text[/dim]}</li>
 *   <li>{@code `code`} → {@code [bold]code[/bold]}</li>
 *   <li>{@code # Heading} → {@code [bold]Heading[/bold]}</li>
 *   <li>{@code ---} alone on a line → a box-drawing horizontal rule</li>
 * </ul>
 * Raw {@code [} characters (other than those in generated tags) are escaped
 * to {@code [[} so they are not misinterpreted by the Tamboui markup parser.
 */
final class MarkdownRenderer {

    private static final String HR = "─────────────────────────────────────────";

    // Patterns for inline markup — order matters: longer delimiters first.
    private static final Pattern BOLD_DOUBLE_ASTERISK = Pattern.compile("\\*\\*(.+?)\\*\\*");
    private static final Pattern BOLD_DOUBLE_UNDERSCORE = Pattern.compile("__(.+?)__");
    private static final Pattern ITALIC_ASTERISK = Pattern.compile("\\*(.+?)\\*");
    private static final Pattern ITALIC_UNDERSCORE = Pattern.compile("_(.+?)_");
    private static final Pattern INLINE_CODE = Pattern.compile("`(.+?)`");

    private MarkdownRenderer() {
    }

    /**
     * Converts {@code md} (potentially multi-line Markdown) to Tamboui markup.
     *
     * @param md the Markdown source; may be null (returns empty string)
     * @return Tamboui markup string ready for {@code markupText()}
     */
    static String render(String md) {
        if (md == null || md.isEmpty()) {
            return "";
        }
        String[] lines = md.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(renderLine(lines[i]));
        }
        return sb.toString();
    }

    private static String renderLine(String line) {
        // Horizontal rule: "---" alone on a line (possibly with spaces).
        if (line.trim().equals("---")) {
            return HR;
        }
        // H1 heading: starts with "# ".
        if (line.startsWith("# ")) {
            String rest = line.substring(2);
            // Escape raw brackets in the rest before wrapping in markup.
            return "[bold]" + escapeBrackets(rest) + "[/bold]";
        }
        // For all other lines, escape raw brackets first, then apply inline markup.
        String escaped = escapeBrackets(line);
        escaped = BOLD_DOUBLE_ASTERISK.matcher(escaped).replaceAll("[bold]$1[/bold]");
        escaped = BOLD_DOUBLE_UNDERSCORE.matcher(escaped).replaceAll("[bold]$1[/bold]");
        escaped = INLINE_CODE.matcher(escaped).replaceAll("[bold]$1[/bold]");
        escaped = ITALIC_ASTERISK.matcher(escaped).replaceAll("[dim]$1[/dim]");
        escaped = ITALIC_UNDERSCORE.matcher(escaped).replaceAll("[dim]$1[/dim]");
        return escaped;
    }

    /**
     * Escapes {@code [} and {@code ]} characters in raw user text so they are not
     * misinterpreted as Tamboui markup tags. Escaping is done before inline markup
     * is injected, so generated tags (e.g. {@code [bold]}) are unaffected.
     * <p>
     * Tamboui uses {@code [[} to produce a literal {@code [}. However, {@code [[text]]}
     * still contains {@code [text]} as a substring and would leak through markup-agnostic
     * tests. We therefore use a backslash prefix ({@code \[}) which definitively breaks
     * the pattern — matching the {@code \[} or {@code [[} option stated in the plan.
     */
    private static String escapeBrackets(String text) {
        return text.replace("[", "\\[").replace("]", "\\]");
    }
}
