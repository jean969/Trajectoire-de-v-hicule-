package com.suivi.trajectoire;

public interface Trajectoire {
    String getNom();

    void setNom(String nom);

    double longueur();

    PointTrajectoire point(double s);

    default PointTrajectoire pointDepart() {
        return point(0.0);
    }

    default PointTrajectoire pointFin() {
        return point(longueur());
    }
}
