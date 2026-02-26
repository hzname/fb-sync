package com.fbsync.model;

/**
 * Function Block synchronization status
 */
public enum FbStatus {
    SYNCED,           // Local matches library
    LOCAL_MODIFIED,   // Local has uncommitted changes
    CAN_UPDATE,       // Library has newer version, no local changes
    CONFLICT,         // Both local and library modified
    NOT_IN_LIBRARY,   // Local only, not in central library
    UNKNOWN           // Status not determined
}