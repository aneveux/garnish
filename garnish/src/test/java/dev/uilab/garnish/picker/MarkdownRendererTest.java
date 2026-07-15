/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.uilab.garnish.picker;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TDD baseline for MarkdownRenderer — all tests compile-fail until
 * dev.uilab.garnish.picker.MarkdownRenderer is created (plan #003).
 *
 * MarkdownRenderer converts a subset of Markdown syntax to Tamboui rich-text
 * markup. The expected markup tokens ([bold], [dim], [/bold]) are placeholders;
 * the exact escape sequences must match whatever Tamboui's richText() parser
 * accepts. Update the assertion strings once the real tokens are known.
 */
@DisplayName("MarkdownRenderer — inline markup conversion")
class MarkdownRendererTest {

    // ── bold ──────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("**text** renders bold markup around the inner word")
    void bold_doubleAsterisks() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("**hello**");
        assertThat(result)
                .as("double-asterisk bold must produce bold markup and preserve inner text")
                .contains("hello")
                .contains("[bold]")
                .contains("[/bold]");
    }

    @Test
    @DisplayName("__text__ renders bold markup around the inner word")
    void bold_doubleUnderscores() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("__world__");
        assertThat(result)
                .as("double-underscore bold must produce bold markup and preserve inner text")
                .contains("world")
                .contains("[bold]");
    }

    // ── italic ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("*text* renders dim/italic markup around the inner word")
    void italic_singleAsterisk() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("*hi*");
        assertThat(result)
                .as("single-asterisk italic must produce dim/italic markup and preserve inner text")
                .contains("hi")
                .contains("[dim]");
    }

    @Test
    @DisplayName("_text_ renders dim/italic markup around the inner word")
    void italic_singleUnderscore() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("_hi_");
        assertThat(result)
                .as("single-underscore italic must produce dim/italic markup and preserve inner text")
                .contains("hi")
                .contains("[dim]");
    }

    // ── inline code ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("`code` renders bold markup for inline code spans")
    void inlineCode_backtick() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("`code`");
        assertThat(result)
                .as("backtick inline code must produce bold markup and preserve inner text")
                .contains("code")
                .contains("[bold]");
    }

    // ── heading ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("# Title renders bold markup for h1 headings")
    void heading_h1() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("# Title");
        assertThat(result)
                .as("h1 heading must produce bold markup and preserve heading text")
                .contains("Title")
                .contains("[bold]");
    }

    // ── horizontal rule ───────────────────────────────────────────────────────

    @Test
    @DisplayName("--- renders a horizontal rule as at least 3 consecutive dashes or box-drawing")
    void horizontalRule_dashdash() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("---");
        assertThat(result)
                .as("--- must render as a visible horizontal rule (3+ dashes or box-drawing chars)")
                .satisfiesAnyOf(
                        r -> assertThat(r).contains("───"),
                        r -> assertThat(r).contains("---"),
                        r -> assertThat(r).matches(".*[-─]{3,}.*")
                );
    }

    // ── bracket escape ────────────────────────────────────────────────────────

    @Test
    @DisplayName("stray [here] bracket is escaped so it does not leak as raw markup")
    void escapesStrayBracket() {
        // compile-fails: MarkdownRenderer does not exist yet
        String result = MarkdownRenderer.render("see [here]");
        assertThat(result)
                .as("literal [here] must be escaped; the raw string '[here]' must not appear")
                .doesNotContain("[here]");
    }
}
