/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package me.neveux.garnish.picker;

/**
 * Where the preview pane sits relative to the query and result list.
 */
public enum PreviewPosition {

    /** Preview to the right of the list (the fzf default). */
    RIGHT,

    /** Preview below the list. */
    BOTTOM,

    /** No preview pane, even if a preview provider is set. */
    NONE
}
