package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.commande.LoiCommandeReference;
import com.suivi.trajectoire.ArcDeCercle;
import com.suivi.trajectoire.PointTrajectoire;
import com.suivi.trajectoire.Segment;
import com.suivi.trajectoire.TrajectoireComposee;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;
import com.suivi.vehicule.Vehicule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SimulationTest {

    private static Simulateur simulateur(TrajectoireComposee t, Integrateur integrateur,
                                         double dt, double vP) {
        ParametresVehicule params = ParametresVehicule.defaut();
        return new Simulateur(new Vehicule(params, new EtatVehicule(0, 0, 0)),
                t, new LoiCommandeReference(), integrateur, dt, vP);
    }

    @Test
    void suiviLigneDroiteErreurQuasiNulle() {
        TrajectoireComposee t = new TrajectoireComposee("ligne");
        t.ajouter(new Segment("s", 0, 0, 0, 50));

        ParametresVehicule params = ParametresVehicule.defaut();
        EtatVehicule e0 = new EtatVehicule(0, 0, 0);
        Vehicule v = new Vehicule(params, e0);
        Simulateur sim = new Simulateur(v, t, new LoiCommandeReference(), new IntegrateurRK4(), 0.02, 5.0);
        ResultatSimulation res = sim.simulerComplet();

        assertTrue(sim.isTermine());
        assertEquals(50.0, v.getEtat().getX(), 0.2);
        assertEquals(0.0, v.getEtat().getY(), 1e-3);
        assertEquals(0.0, v.getEtat().getTheta(), 1e-3);
        assertTrue(res.getStatistiques().getErreurLateraleMax() < 1e-3);
    }

    @Test
    void suiviArcDeCercle() {
        TrajectoireComposee t = new TrajectoireComposee("cercle");
        t.ajouter(new ArcDeCercle("arc", 0, 0, 0, 15, Math.PI / 2));

        ParametresVehicule params = ParametresVehicule.defaut();
        EtatVehicule e0 = new EtatVehicule(0, 0, 0);
        Vehicule v = new Vehicule(params, e0);
        Simulateur sim = new Simulateur(v, t, new LoiCommandeReference(), new IntegrateurRK4(), 0.02, 5.0);
        ResultatSimulation res = sim.simulerComplet();

        assertTrue(sim.isTermine());
        // Fin d'un quart de cercle rayon 15 depuis (0,0,theta=0) : (15,15)
        assertEquals(15.0, v.getEtat().getX(), 0.3);
        assertEquals(15.0, v.getEtat().getY(), 0.3);
        assertEquals(Math.PI / 2, normalize(v.getEtat().getTheta()), 1e-2);
        assertTrue(res.getStatistiques().getErreurLateraleMax() < 0.05);
    }

    @Test
    void loiCommandeReferenceCalculeVitesseCentreInertie() {
        LoiCommandeReference loi = new LoiCommandeReference();
        // ligne droite => delta=0, v = vP
        Commande c = loi.calculer(0.0, 10.0, 2.5, 1.2);
        assertEquals(0.0, c.delta(), 1e-9);
        assertEquals(10.0, c.vCentreInertie(), 1e-9);

        // virage kappa = 0.1 (R=10), L=2.5, d=1.2, vP=10
        Commande c2 = loi.calculer(0.1, 10.0, 2.5, 1.2);
        assertEquals(Math.atan(2.5 * 0.1), c2.delta(), 1e-9);
        assertEquals(10.0 * Math.hypot(1.0, 1.2 * 0.1), c2.vCentreInertie(), 1e-9);
        assertTrue(c2.vCentreInertie() > 10.0); // G va plus vite que P en virage
    }

    @Test
    void eulerMoinsPreciseQueRK4SurArc() {
        TrajectoireComposee t = new TrajectoireComposee("cercle");
        t.ajouter(new ArcDeCercle("arc", 0, 0, 0, 15, Math.PI / 2));
        ParametresVehicule params = ParametresVehicule.defaut();

        Simulateur euler = new Simulateur(new Vehicule(params, new EtatVehicule(0, 0, 0)), t,
                new LoiCommandeReference(), new IntegrateurEuler(), 0.05, 5.0);
        ResultatSimulation resEuler = euler.simulerComplet();

        Simulateur rk4 = new Simulateur(new Vehicule(params, new EtatVehicule(0, 0, 0)), t,
                new LoiCommandeReference(), new IntegrateurRK4(), 0.05, 5.0);
        ResultatSimulation resRk4 = rk4.simulerComplet();

        assertTrue(resRk4.getStatistiques().getErreurLateraleMax() <= resEuler.getStatistiques().getErreurLateraleMax() + 1e-9);
    }

    @Test
    void braquageSatureEstDetecte() {
        // R = 3 m < rayon minimal (≈ 3,57 m pour deltaMax = 35°)
        TrajectoireComposee t = new TrajectoireComposee("serre");
        t.ajouter(new ArcDeCercle("arc", 0, 0, 0, 3, Math.PI / 2));

        ResultatSimulation res = simulateur(t, new IntegrateurRK4(), 0.02, 5.0).simulerComplet();

        assertTrue(res.isBraquageSature());
        assertFalse(res.getEchantillons().isEmpty());
    }

    @Test
    void simulateurRefuseLesParametresInvalides() {
        TrajectoireComposee t = new TrajectoireComposee("t");
        t.ajouter(new Segment("s", 0, 0, 0, 10));

        assertThrows(IllegalArgumentException.class,
                () -> simulateur(t, new IntegrateurRK4(), 0.0, 5.0));
        assertThrows(IllegalArgumentException.class,
                () -> simulateur(t, new IntegrateurRK4(), -0.02, 5.0));
        assertThrows(IllegalArgumentException.class,
                () -> simulateur(t, new IntegrateurRK4(), Double.NaN, 5.0));
        assertThrows(IllegalArgumentException.class,
                () -> simulateur(t, new IntegrateurRK4(), 0.02, -1.0));
        assertThrows(IllegalArgumentException.class,
                () -> simulateur(t, new IntegrateurRK4(), 0.02, Double.POSITIVE_INFINITY));
    }

    @Test
    void erreurLateraleEstPositiveALaGauche() {
        EtatVehicule etat = new EtatVehicule(0, 1, 0);
        PointTrajectoire ref = new PointTrajectoire(0, 0, 0, 0, 0);
        assertEquals(1.0, Simulateur.erreurLaterale(etat, ref), 1e-9);
    }

    private double normalize(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }
}
