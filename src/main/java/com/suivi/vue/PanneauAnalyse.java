package com.suivi.vue;

import com.suivi.simulation.Echantillon;
import com.suivi.simulation.ResultatSimulation;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Panneau « Analyse des erreurs de suivi » : deux graphiques temps réel
 * (erreur latérale e_y et erreur d'orientation e_theta) + statistiques.
 *
 * <p>Les statistiques sont accumulées de façon incrémentale et le rafraîchissement
 * graphique est limité à environ 10 Hz : le panneau peut être appelé à chaque
 * image sans reconstruire les séries ni recalculer toute la moyenne.</p>
 */
public class PanneauAnalyse extends VBox {

    private static final long PERIODE_RAFRAICHISSEMENT_NS = 100_000_000L; // 10 Hz

    private final GraphiqueSerie graphiqueLateral = new GraphiqueSerie();
    private final GraphiqueSerie graphiqueOrientation = new GraphiqueSerie();

    private final Label moyenneLat = statValue();
    private final Label maxLat = statValue();
    private final Label rmsLat = statValue();
    private final Label moyenneAng = statValue();
    private final Label maxAng = statValue();
    private final Label rmsAng = statValue();

    private final Button btnComparer = miniBouton("COMPARER RK4 / EULER",
            "Comparer les deux intégrateurs sur la trajectoire courante");
    private final Button btnExportCsv = miniBouton("EXPORT CSV",
            "Exporter les échantillons d'erreur au format CSV");
    private final Button btnExportPng = miniBouton("CAPTURE PNG",
            "Enregistrer ce panneau d'analyse en image PNG");

    // Accumulateurs incrémentaux
    private ResultatSimulation dernierResultat;
    private int traites;
    private int dernierCompte = -1;
    private long dernierRafraichissement;
    private double sommeLat;
    private double sommeLat2;
    private double sommeAng;
    private double sommeAng2;
    private double maxLateral;
    private double maxOrientation;

    public PanneauAnalyse() {
        getStyleClass().add("card");
        setSpacing(10);
        setMinHeight(196);
        setPrefHeight(212);

        Region barre = new Region();
        barre.getStyleClass().add("accent-blue");
        Label titre = new Label("ANALYSE DES ERREURS DE SUIVI");
        titre.getStyleClass().add("card-title");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label live = new Label("TEMPS RÉEL");
        live.getStyleClass().add("card-chip");

        HBox entete = new HBox(8, barre, titre, espace, live,
                btnComparer, btnExportCsv, btnExportPng);
        entete.setAlignment(Pos.CENTER_LEFT);

        VBox carteLat = carteGraphique("Erreur latérale   e_y (m)", graphiqueLateral);
        VBox carteAng = carteGraphique("Erreur d'orientation   e_θ (°)", graphiqueOrientation);
        HBox.setHgrow(carteLat, Priority.ALWAYS);
        HBox.setHgrow(carteAng, Priority.ALWAYS);

        HBox contenu = new HBox(12, carteLat, carteAng, carteStatistiques());
        VBox.setVgrow(contenu, Priority.ALWAYS);

        getChildren().addAll(entete, contenu);
        maj(null);
    }

    private Button miniBouton(String texte, String aide) {
        Button b = new Button(texte);
        b.getStyleClass().addAll("btn-ghost", "btn-mini");
        b.setTooltip(new Tooltip(aide));
        return b;
    }

    private VBox carteGraphique(String titre, GraphiqueSerie graphique) {
        VBox boite = new VBox(6);
        boite.getStyleClass().add("inset-panel");
        Label label = new Label(titre);
        label.getStyleClass().add("chart-title");
        VBox.setVgrow(graphique, Priority.ALWAYS);
        boite.getChildren().addAll(label, graphique);
        return boite;
    }

    private VBox carteStatistiques() {
        VBox boite = new VBox(8);
        boite.getStyleClass().add("inset-panel");
        boite.setMinWidth(190);
        boite.setPrefWidth(200);
        boite.setMaxWidth(210);

        Label titre = new Label("STATISTIQUES");
        titre.getStyleClass().add("chart-title");

        GridPane grille = new GridPane();
        grille.setHgap(12);
        grille.setVgap(7);
        grille.add(statHead("MÉTRIQUE"), 0, 0);
        grille.add(statHead("e_y (m)"), 1, 0);
        grille.add(statHead("e_θ (°)"), 2, 0);

        grille.add(statLabel("Moyenne"), 0, 1);
        grille.add(moyenneLat, 1, 1);
        grille.add(moyenneAng, 2, 1);

        grille.add(statLabel("Écart max"), 0, 2);
        grille.add(maxLat, 1, 2);
        grille.add(maxAng, 2, 2);

        grille.add(statLabel("RMS"), 0, 3);
        grille.add(rmsLat, 1, 3);
        grille.add(rmsAng, 2, 3);

        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(64);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setMinWidth(52);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setMinWidth(52);
        grille.getColumnConstraints().addAll(c0, c1, c2);

        boite.getChildren().addAll(titre, grille);
        return boite;
    }

    private Label statHead(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("stat-head");
        return l;
    }

    private Label statLabel(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("stat-label");
        return l;
    }

    private static Label statValue() {
        Label l = new Label("—");
        l.getStyleClass().add("stat-value");
        return l;
    }

    public void maj(ResultatSimulation resultat) {
        List<Echantillon> echantillons = resultat == null ? List.of() : resultat.getEchantillons();
        int n = echantillons.size();

        boolean nouveauResultat = resultat != dernierResultat;
        if (!nouveauResultat && n == dernierCompte) {
            return;
        }

        boolean finalise = resultat != null
                && resultat.getMessageArret() != null
                && !resultat.getMessageArret().isEmpty();
        long maintenant = System.nanoTime();
        if (!nouveauResultat && !finalise
                && maintenant - dernierRafraichissement < PERIODE_RAFRAICHISSEMENT_NS) {
            return;
        }

        if (nouveauResultat) {
            reinitialiserAccumulateurs();
            dernierResultat = resultat;
        }

        for (int i = traites; i < n; i++) {
            Echantillon e = echantillons.get(i);
            double ey = e.erreurLaterale();
            double ea = Math.toDegrees(e.erreurOrientation());
            sommeLat += Math.abs(ey);
            sommeLat2 += ey * ey;
            sommeAng += Math.abs(ea);
            sommeAng2 += ea * ea;
            maxLateral = Math.max(maxLateral, Math.abs(ey));
            maxOrientation = Math.max(maxOrientation, Math.abs(ea));
        }
        traites = n;
        dernierCompte = n;
        dernierRafraichissement = maintenant;

        graphiqueLateral.maj(echantillons, Echantillon::erreurLaterale);
        graphiqueOrientation.maj(echantillons, e -> Math.toDegrees(e.erreurOrientation()));

        if (n == 0) {
            moyenneLat.setText("—");
            maxLat.setText("—");
            rmsLat.setText("—");
            moyenneAng.setText("—");
            maxAng.setText("—");
            rmsAng.setText("—");
            return;
        }

        moyenneLat.setText(String.format("%.4f", sommeLat / n));
        maxLat.setText(String.format("%.4f", maxLateral));
        rmsLat.setText(String.format("%.4f", Math.sqrt(sommeLat2 / n)));

        moyenneAng.setText(String.format("%.2f", sommeAng / n));
        maxAng.setText(String.format("%.2f", maxOrientation));
        rmsAng.setText(String.format("%.2f", Math.sqrt(sommeAng2 / n)));
    }

    /** Force un rafraîchissement immédiat (pause, capture, export). */
    public void forcerMaj(ResultatSimulation resultat) {
        dernierRafraichissement = 0;
        maj(resultat);
    }

    private void reinitialiserAccumulateurs() {
        traites = 0;
        dernierCompte = -1;
        sommeLat = 0;
        sommeLat2 = 0;
        sommeAng = 0;
        sommeAng2 = 0;
        maxLateral = 0;
        maxOrientation = 0;
    }

    public Button getBtnComparer() {
        return btnComparer;
    }

    public Button getBtnExportCsv() {
        return btnExportCsv;
    }

    public Button getBtnExportPng() {
        return btnExportPng;
    }
}
