package com.gathin.tvhome;

/** Stable, argument-free local command identifiers. Not a network protocol or authorization. */
enum TvAction {
    VOLUME_DOWN("mytv:volume_down"), VOLUME_UP("mytv:volume_up"),
    MUTE("mytv:mute"), PICTURE("mytv:picture_settings"),
    SOUND("mytv:sound_settings"), TRICOLOR("mytv:tricolor"),
    QUICK_CONTROL("mytv:quick_control");

    final String id;
    TvAction(String id) { this.id = id; }

    static boolean reserved(String id) { return id != null && id.startsWith("mytv:"); }

    static TvAction parse(String id) {
        for (TvAction action : values()) if (action.id.equals(id)) return action;
        return null;
    }
}
