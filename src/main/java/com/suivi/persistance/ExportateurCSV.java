package com.suivi.persistance;

import com.suivi.simulation.Echantillon;
import com.suivi.simulation.ResultatSimulation;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Exporte les échantillons d'une simulation au format CSV séparé par des
 * points-virgules (compatible tableur français). Les angles sont en degrés.
 */
public class ExportateurCSV {

    private static final String ENTETE =
            "temps_s;x_m;y_m;theta_deg;v_m_s;delta_deg;s_ref_m;erreur_laterale_m;erreur_orientation_deg";

    public void ecrire(ResultatSimulation resultat, Path fichier) throws IOException {
        if (resultat == null) {
            throw new IOException("Aucun résultat de simulation à exporter");
        }
        try (BufferedWriter w = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) {
            w.write(ENTETE);
            w.newLine();
            for (Echantillon e : resultat.getEchantillons()) {
                w.write(String.format(Locale.US,
                        "%.5f;%.6f;%.6f;%.5f;%.5f;%.5f;%.6f;%.6f;%.5f",
                        e.temps(),
                        e.x(),
                        e.y(),
                        Math.toDegrees(e.theta()),
                        e.v(),
                        Math.toDegrees(e.delta()),
                        e.sRef(),
                        e.erreurLaterale(),
                        Math.toDegrees(e.erreurOrientation())));
                w.newLine();
            }
        }
    }
}
