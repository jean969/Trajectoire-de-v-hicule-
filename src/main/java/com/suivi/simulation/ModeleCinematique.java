package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;

public final class ModeleCinematique {
    private ModeleCinematique() {}

    public static Derivee derivee(EtatVehicule e, Commande cmd, ParametresVehicule p) {
        double delta = cmd.delta();
        double kappaCmd = Math.tan(delta) / p.getEmpattement();
        double denom = Math.hypot(1.0, p.getDistanceCentreInertie() * kappaCmd);
        double vP = (denom == 0) ? 0.0 : cmd.vCentreInertie() / denom;
        return new Derivee(
                vP * Math.cos(e.getTheta()),
                vP * Math.sin(e.getTheta()),
                vP * Math.tan(delta) / p.getEmpattement(),
                vP
        );
    }

    public record Derivee(double dx, double dy, double dtheta, double vP) {}
}

