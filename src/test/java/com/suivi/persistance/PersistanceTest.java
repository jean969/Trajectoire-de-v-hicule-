package com.suivi.persistance;

import com.suivi.trajectoire.ArcDeCercle;
import com.suivi.trajectoire.Segment;
import com.suivi.trajectoire.TrajectoireComposee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistanceTest {

    @TempDir
    Path dossier;

    @Test
    void allerRetourConserveLesMorceauxEtLesAccents() throws IOException {
        TrajectoireComposee originale = new TrajectoireComposee("Parcours été à gauche");
        originale.ajouter(new Segment("Ligne départ", 0, 0, 0, 30));
        originale.ajouter(new ArcDeCercle("Virage à gauche", 0, 0, 0, 12, Math.PI / 2));
        originale.recalculerChainage();
        originale.ajouter(new Segment("Ligne arrivée", 0, 0, 0, 20));
        originale.recalculerChainage();

        Path fichier = dossier.resolve("parcours.traj");
        new EcrivainTrajectoire().ecrire(originale, fichier);

        TrajectoireComposee relue = new LecteurTrajectoire().lire(fichier);

        assertEquals(originale.getNom(), relue.getNom());
        assertEquals(3, relue.getMorceaux().size());
        assertEquals(originale.longueur(), relue.longueur(), 1e-6);
        assertTrue(relue.getMorceaux().get(1) instanceof ArcDeCercle);
        assertEquals("Virage à gauche", relue.getMorceaux().get(1).getNom());
        assertEquals("OK", relue.verifierContinuite(1e-6, 1e-6));
    }

    @Test
    void fichierCsvContientEnteteEtToutesLesLignes() throws IOException {
        var resultat = new com.suivi.simulation.ResultatSimulation();
        resultat.ajouter(new com.suivi.simulation.Echantillon(0.0, 0, 0, 0, 5, 0, 0, 0.01, 0.001));
        resultat.ajouter(new com.suivi.simulation.Echantillon(0.02, 0.1, 0.01, 0.02, 5, 0.03, 0.1, 0.02, 0.002));

        Path fichier = dossier.resolve("erreurs.csv");
        new ExportateurCSV().ecrire(resultat, fichier);

        List<String> lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        assertEquals(3, lignes.size());
        assertTrue(lignes.get(0).startsWith("temps_s;x_m;y_m;theta_deg"));
        assertTrue(lignes.get(1).contains("0.010000"));
        assertTrue(lignes.get(2).contains("0.020000"));
    }

    @Test
    void lecteurRefuseUnEnteteInvalide() throws IOException {
        Path fichier = dossier.resolve("invalide.traj");
        Files.writeString(fichier, "PAS_UNE_TRAJECTOIRE\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> new LecteurTrajectoire().lire(fichier));
    }
}
