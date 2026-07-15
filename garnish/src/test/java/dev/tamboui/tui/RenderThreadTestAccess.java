/*
 * Copyright garnish contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.tui;

/**
 * Test-only bridge to Tamboui's package-private render-thread marker.
 * <p>
 * Tamboui enforces that rendering happens on a marked render thread. The marker
 * lives in {@link RenderThread} with package-private visibility and is normally
 * set by {@code TuiRunner}. To render an element headlessly in a unit test we
 * mark the current (test) thread from within Tamboui's own package.
 */
public final class RenderThreadTestAccess {

    private RenderThreadTestAccess() {
    }

    /** Marks the current thread as a render thread. */
    public static void mark() {
        RenderThread.markAsRenderThread();
    }

    /** Clears the render-thread mark from the current thread. */
    public static void clear() {
        RenderThread.clearRenderThread();
    }
}
