package com.suivi.trajectoire;

import com.suivi.vehicule.ParametresVehicule;

public final class ValidationTrajectoire {
    private ValidationTrajectoire() {}

    public static void verifierRayonCompatible(ArcDeCercle arc, ParametresVehicule params) {
        double rayonMin = params.rayonBraquageMin();
        if (arc.getRayon() < rayonMin) {
            throw new IllegalArgumentException(String.format(
                    "Rayon %.3f m trop petit pour deltaMax (rayon min = %.3f m)", arc.getRayon(), rayonMin));
        }
    }
}
