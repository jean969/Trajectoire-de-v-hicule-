package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;

/**
 * Modèle cinématique bicyclette appliqué au point P (milieu essieu arrière).
 *
 * x'     = vP * cos(theta)
 * y'     = vP * sin(theta)
 * theta' = vP * tan(delta) / L  = vP * kappa
 *
 * La commande fournit delta et la vitesse du centre d'inertie vG. Pour intégrer la
 * pose de P on utilise la vitesse de P : vP = vG / hypot(1, d*kappa_cmd) où kappa_cmd = tan(delta)/L.
 */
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
