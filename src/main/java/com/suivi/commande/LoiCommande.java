package com.suivi.commande;

public interface LoiCommande {
    /**
     * @param kappa courbure de la trajectoire de référence en P (1/m)
     * @param vP    vitesse souhaitée du point P (m/s)
     * @param L     empattement (m)
     * @param d     distance P -> centre d'inertie (m)
     */
    Commande calculer(double kappa, double vP, double L, double d);
}
