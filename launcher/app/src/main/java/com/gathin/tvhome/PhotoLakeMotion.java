package com.gathin.tvhome;

/** Compatibility entry for the original lake regression tests. */
final class PhotoLakeMotion {
    private PhotoLakeMotion() {}
    static void mesh(float[] vertices,int columns,int rows,float phase,float strength) {
        PhotoWaterMotion.mesh(PhotoWaterMotion.Profile.LAKE,vertices,columns,rows,phase,strength);
    }
}
