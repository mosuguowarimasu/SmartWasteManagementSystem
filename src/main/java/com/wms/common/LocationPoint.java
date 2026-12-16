package com.wms.common;

import java.util.List;
import java.util.Optional;

/**
 * fixed place in the building the user can say "i am here" at.
 * kept as constants here so client and server know the same list without an extra request.
 * id is letters and digits only, it goes into the address (/bins/nearest?point=S1)
 */
public record LocationPoint(String id, String name, int floor, int x, int y) {

    // stairs are also where the collector route starts
    public static final List<LocationPoint> ALL = List.of(
            new LocationPoint("E1", "Entrance (floor 1)", 1, 15, 0),
            new LocationPoint("S1", "Stairs (floor 1)", 1, 2, 3),
            new LocationPoint("L1", "Lift (floor 1)", 1, 21, 8),
            new LocationPoint("S2", "Stairs (floor 2)", 2, 2, 3),
            new LocationPoint("L2", "Lift (floor 2)", 2, 21, 8),
            new LocationPoint("S3", "Stairs (floor 3)", 3, 2, 3),
            new LocationPoint("L3", "Lift (floor 3)", 3, 21, 8)
    );

    /** point with this id, empty if there is none (or id is null) */
    public static Optional<LocationPoint> find(String id) {
        return ALL.stream().filter(p -> p.id.equals(id)).findFirst();
    }

    // combo box in the gui shows this
    @Override
    public String toString() {
        return name;
    }
}
