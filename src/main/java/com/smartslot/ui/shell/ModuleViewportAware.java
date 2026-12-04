package com.smartslot.ui.shell;

/**
 * Optional hook for workspace modules that should align their primary content when shown.
 * Implementations must not force ancestor scrolling after every asynchronous repaint.
 */
public interface ModuleViewportAware {

    /** Invoked on the EDT after the shell shows this module and resets the primary workspace scroll. */
    void onModuleShown();
}
