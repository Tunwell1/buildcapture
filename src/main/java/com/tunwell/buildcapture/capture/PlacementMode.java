package com.tunwell.buildcapture.capture;

/** Whether template air clears gaps and whether existing terrain may be replaced. */
public enum PlacementMode {
    INCLUDE_AIR("include_air"), SKIP_AIR("skip_air"), AIR_ONLY("air_only");

    public final String key;

    PlacementMode(String key) {
        this.key = "buildcapture.capture.gui." + key;
    }

    public PlacementMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
