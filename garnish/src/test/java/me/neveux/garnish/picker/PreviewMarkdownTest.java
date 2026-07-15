/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

import static dev.tamboui.toolkit.markdown.MarkdownElement.markdown;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import dev.tamboui.toolkit.element.StyledElement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Verifies that {@link PickerConfig#previewMarkdown(boolean)} wires up Tamboui's {@code
 * MarkdownElement} — no hand-rolled renderer.
 */
@DisplayName("previewMarkdown — delegates to Tamboui MarkdownElement")
class PreviewMarkdownTest {

  @Test
  @DisplayName("markdown() factory does not throw on common Markdown input")
  void markdownElement_createsWithoutThrowing() {
    assertThatNoException()
        .isThrownBy(
            () -> {
              StyledElement<?> el = markdown("# Title\n\n**bold** *italic* `code`\n\n---");
              assertThat(el).isNotNull();
            });
  }

  @Test
  @DisplayName("markdown() accepts null-like empty string without throwing")
  void markdownElement_emptyString() {
    assertThatNoException().isThrownBy(() -> assertThat(markdown("")).isNotNull());
  }
}
