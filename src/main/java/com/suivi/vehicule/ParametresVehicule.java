package com.suivi.vehicule;

public class ParametresVehicule {
    private final double empattement;       // L (m)
    private final double distanceCentreInertie; // d (m), distance P -> G
    private final double deltaMax;           // rad
    private final double vMax;               // m/s (vitesse du centre d'inertie)

    public ParametresVehicule(double empattement, double distanceCentreInertie, double deltaMax, double vMax) {
        if (empattement <= 0) throw new IllegalArgumentException("L doit être > 0");
        if (distanceCentreInertie < 0) throw new IllegalArgumentException("d doit être >= 0");
        if (deltaMax <= 0) throw new IllegalArgumentException("deltaMax doit être > 0");
        if (vMax <= 0) throw new IllegalArgumentException("vMax doit être > 0");
        this.empattement = empattement;
        this.distanceCentreInertie = distanceCentreInertie;
        this.deltaMax = deltaMax;
        this.vMax = vMax;
    }

    public static ParametresVehicule defaut() {
        // Valeurs raisonnables pour une voiture (démo) ; à adapter au sujet
        return new ParametresVehicule(2.5, 1.2, Math.toRadians(35), 30.0);
    }

    public double getEmpattement() { return empattement; }
    public double getDistanceCentreInertie() { return distanceCentreInertie; }
    public double getDeltaMax() { return deltaMax; }
    public double getVMax() { return vMax; }

    public double rayonBraquageMin() {
        return empattement / Math.tan(deltaMax);
    }
}
