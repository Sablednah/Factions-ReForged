package com.sablednah.factions.client.compat;

/** The one shape of 1.21.11's {@code GizmoStyle} the border uses: a filled surface. See {@link Gizmos}. */
public record GizmoStyle(int fill) {

    public static GizmoStyle fill(int argb) {
        return new GizmoStyle(argb);
    }
}
