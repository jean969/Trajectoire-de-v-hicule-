package com.suivi.commande;

public record Commande(double vCentreInertie, double delta) {
    public Commande saturee(double vMax, double deltaMax) {
        double vSat = Math.max(0.0, Math.min(vCentreInertie, vMax));
        double dSat = Math.max(-deltaMax, Math.min(delta, deltaMax));
        return new Commande(vSat, dSat);
    }
}
