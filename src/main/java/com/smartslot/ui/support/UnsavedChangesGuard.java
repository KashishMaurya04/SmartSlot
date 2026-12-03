package com.smartslot.ui.support;

/**
 * Optional capability for workspace panels that stage edits before Save.
 */
public interface UnsavedChangesGuard {

    boolean hasUnsavedChanges();

    /** @return true if navigation may proceed */
    boolean confirmDiscardUnsavedChanges();
}
