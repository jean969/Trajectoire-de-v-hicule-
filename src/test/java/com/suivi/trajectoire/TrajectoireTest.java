package com.suivi.trajectoire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrajectoireTest {

    @Test
    void segmentLongueurEtPointFinal() {
        Segment s = new Segment("s1", 0, 0, 0, 10);
        PointTrajectoire fin = s.pointFin();
        assertEquals(10.0, s.longueur(), 1e-9);
        assertEquals(10.0, fin.x(), 1e-9);
        assertEquals(0.0, fin.y(), 1e-9);
        assertEquals(0.0, fin.theta(), 1e-9);
        assertEquals(0.0, fin.courbure(), 1e-9);
    }

    @Test
    void segmentVertical() {
        Segment s = new Segment("s2", 1, 2, Math.PI / 2, 5);
        PointTrajectoire fin = s.pointFin();
        assertEquals(1.0, fin.x(), 1e-9);
        assertEquals(7.0, fin.y(), 1e-9);
        assertEquals(Math.PI / 2, fin.theta(), 1e-9);
    }

    @Test
    void arcQuartDeCercleGauche() {
        ArcDeCercle arc = new ArcDeCercle("a1", 0, 0, 0, 10, Math.PI / 2);
        assertEquals(10 * Math.PI / 2, arc.longueur(), 1e-9);
        PointTrajectoire fin = arc.pointFin();
        assertEquals(10.0, fin.x(), 1e-6);
        assertEquals(10.0, fin.y(), 1e-6);
        assertEquals(Math.PI / 2, fin.theta(), 1e-9);
        assertEquals(0.1, fin.courbure(), 1e-9);
    }

    @Test
    void arcDemiTour() {
        ArcDeCercle arc = new ArcDeCercle("a2", 0, 0, 0, 5, Math.PI);
        PointTrajectoire fin = arc.pointFin();
        assertEquals(0.0, fin.x(), 1e-6);
        assertEquals(10.0, fin.y(), 1e-6);
        assertEquals(Math.PI, Math.abs(normalize(fin.theta())), 1e-6);
    }

    @Test
    void trajectoireComposeeLongueurEtContinuite() {
        TrajectoireComposee t = new TrajectoireComposee("t");
        t.ajouter(new Segment("s1", 0, 0, 0, 10));
        PointTrajectoire fin1 = t.pointFin();
        t.ajouter(new ArcDeCercle("a1", 99, 99, 99, 5, Math.PI / 2)); // volontairement mal placé
        t.recalculerChainage(); // doit réaligner

        assertEquals(10 + 5 * Math.PI / 2, t.longueur(), 1e-9);

        PointTrajectoire debutArc = t.point(10); // jonction
        assertEquals(fin1.x(), debutArc.x(), 1e-9);
        assertEquals(fin1.y(), debutArc.y(), 1e-9);
        assertEquals(fin1.theta(), debutArc.theta(), 1e-9);

        // point au milieu de l'arc
        PointTrajectoire milieuArc = t.point(10 + (5 * Math.PI / 4));
        assertTrue(milieuArc.x() > 10);
        assertTrue(milieuArc.y() > 0);

        assertEquals("OK", t.verifierContinuite(1e-9, 1e-9));
    }

    @Test
    void composeePointFinApresArcPuisSegment() {
        TrajectoireComposee t = new TrajectoireComposee("t2");
        t.ajouter(new ArcDeCercle("a1", 0, 0, 0, 10, Math.PI / 2));
        PointTrajectoire finArc = t.pointFin();
        t.ajouter(new Segment("s1", 0, 0, 0, 5)); // sera réaligné
        t.recalculerChainage();
        PointTrajectoire fin = t.pointFin();
        // après quart de cercle gauche depuis (0,0,theta=0), on est à (10,10,pi/2), puis +5 en y
        assertEquals(10.0, finArc.x(), 1e-6);
        assertEquals(10.0, finArc.y(), 1e-6);
        assertEquals(10.0, fin.x(), 1e-6);
        assertEquals(15.0, fin.y(), 1e-6);
        assertEquals(Math.PI / 2, fin.theta(), 1e-9);
    }

    @Test
    void segmentRefuseLongueurNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Segment("bad", 0, 0, 0, -1));
    }

    @Test
    void versionIncrementeSurChaqueMutation() {
        TrajectoireComposee t = new TrajectoireComposee("version");
        int depart = t.getVersion();

        t.ajouter(new Segment("s1", 0, 0, 0, 10));
        int apresAjout = t.getVersion();
        assertTrue(apresAjout > depart);

        t.ajouter(new Segment("s2", 0, 0, 0, 5));
        assertTrue(t.getVersion() > apresAjout);

        int avantSuppression = t.getVersion();
        t.supprimer(1);
        assertTrue(t.getVersion() > avantSuppression);

        int avantVidage = t.getVersion();
        t.vider();
        assertTrue(t.getVersion() > avantVidage);
    }

    private double normalize(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }
}
