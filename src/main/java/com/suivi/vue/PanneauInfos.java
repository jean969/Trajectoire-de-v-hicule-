package com.suivi.vue;

import com.suivi.simulation.ResultatSimulation;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Carte « État du véhicule » : tuiles de télémétrie en deux colonnes.
 * Affiche uniquement l'état fourni par le moteur de simulation.
 */
public class PanneauInfos extends VBox {

    // Ancre locale pour un affichage GPS estimé (Abidjan) : purement visuel.
    private static final double LAT0 = 5.3599;
    private static final double LON0 = -4.0083;

    private final Label lblTemps = value();
    private final Label lblPos = value();
    private final Label lblTheta = value();
    private final Label lblV = value();
    private final Label lblDelta = value();
    private final Label lblS = value();
    private final Label lblErrLat = value();
    private final Label lblErrAng = value();
    private final Label lblErrMax = value();
    private final Label lblGps = value();
    private final Label lblStatut = valueSmall();
    private final Label lblEtat = new Label("PRÊT");

    public PanneauInfos() {
        getStyleClass().add("card");
        setSpacing(10);

        Region barre = new Region();
        barre.getStyleClass().add("accent-green");
        Label titre = new Label("ÉTAT DU VÉHICULE");
        titre.getStyleClass().add("card-title");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        lblEtat.getStyleClass().add("card-chip");

        HBox entete = new HBox(8, barre, titre, espace, lblEtat);
        entete.setAlignment(Pos.CENTER_LEFT);

        GridPane grille = new GridPane();
        grille.setHgap(8);
        grille.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        c2.setHgrow(Priority.ALWAYS);
        grille.getColumnConstraints().addAll(c1, c2);

        ajouterTuile(grille, 0, 0, "TEMPS", lblTemps);
        ajouterTuile(grille, 1, 0, "VITESSE vP (m/s)", lblV);
        ajouterTuile(grille, 0, 1, "POSITION P (m)", lblPos);
        ajouterTuile(grille, 1, 1, "ORIENTATION θ (°)", lblTheta);
        ajouterTuile(grille, 0, 2, "BRAQUAGE φ (°)", lblDelta);
        ajouterTuile(grille, 1, 2, "DISTANCE s (m)", lblS);
        ajouterTuile(grille, 0, 3, "ERREUR LATÉRALE e_y", lblErrLat);
        ajouterTuile(grille, 1, 3, "ERREUR ORIENT. e_θ", lblErrAng);
        ajouterTuile(grille, 0, 4, "ERREUR MAX e_y", lblErrMax);
        ajouterTuile(grille, 1, 4, "GPS ESTIMÉ", lblGps);
        ajouterTuileLarge(grille, 5, "STATUT DU SUIVI", lblStatut);

        getChildren().addAll(entete, grille);
        maj(null, null, null);
    }

    private void ajouterTuile(GridPane grille, int colonne, int ligne, String libelle, Label valeur) {
        grille.add(tuile(libelle, valeur), colonne, ligne);
    }

    private void ajouterTuileLarge(GridPane grille, int ligne, String libelle, Label valeur) {
        grille.add(tuile(libelle, valeur), 0, ligne, 2, 1);
    }

    private VBox tuile(String libelle, Label valeur) {
        Label l = new Label(libelle);
        l.getStyleClass().add("tile-label");
        VBox boite = new VBox(3, l, valeur);
        boite.getStyleClass().add("tile");
        boite.setMaxWidth(Double.MAX_VALUE);
        return boite;
    }

    private Label value() {
        Label l = new Label("—");
        l.getStyleClass().add("tile-value");
        return l;
    }

    private Label valueSmall() {
        Label l = new Label("—");
        l.getStyleClass().add("tile-value-small");
        return l;
    }

    public void maj(EtatVehicule etat, ResultatSimulation resultat, ParametresVehicule parametres) {
        if (etat == null) {
            lblTemps.setText("—");
            lblPos.setText("—");
            lblTheta.setText("—");
            lblV.setText("—");
            lblDelta.setText("—");
            lblS.setText("—");
            lblErrLat.setText("—");
            lblErrAng.setText("—");
            lblErrMax.setText("—");
            lblGps.setText("—");
            lblStatut.setText("—");
            retirerNiveaux(lblErrLat);
            retirerNiveaux(lblErrAng);
            return;
        }

        lblTemps.setText(String.format("%.2f", etat.getTemps()));
        lblPos.setText(String.format("(%.2f, %.2f)", etat.getX(), etat.getY()));
        lblTheta.setText(String.format("%.2f", Math.toDegrees(etat.getTheta())));
        lblDelta.setText(String.format("%.2f", Math.toDegrees(etat.getDelta())));
        lblS.setText(String.format("%.2f", etat.getSParcouru()));

        double vP = etat.getV();
        if (parametres != null) {
            double kappaCmd = Math.tan(etat.getDelta()) / parametres.getEmpattement();
            vP = etat.getV() / Math.hypot(1.0, parametres.getDistanceCentreInertie() * kappaCmd);
        }
        lblV.setText(String.format("%.2f", vP));

        lblGps.setText(gps(etat.getX(), etat.getY()));

        if (resultat != null && !resultat.getEchantillons().isEmpty()) {
            var dernier = resultat.getEchantillons().get(resultat.getEchantillons().size() - 1);
            double errLat = dernier.erreurLaterale();
            double errAng = Math.toDegrees(dernier.erreurOrientation());
            lblErrLat.setText(String.format("%.4f", errLat));
            lblErrAng.setText(String.format("%.2f", errAng));
            lblErrMax.setText(String.format("%.4f", resultat.getStatistiques().getErreurLateraleMax()));
            appliquerNiveau(lblErrLat, Math.abs(errLat), 0.15, 0.50);
            appliquerNiveau(lblErrAng, Math.abs(errAng), 2.0, 8.0);

            String statut;
            if (resultat.getMessageArret() == null || resultat.getMessageArret().isEmpty()) {
                statut = "EN COURS";
            } else {
                statut = resultat.getMessageArret();
            }
            if (resultat.isBraquageSature()) {
                statut += " · BRAQUAGE SATURÉ";
            }
            lblStatut.setText(statut);
        } else {
            lblErrLat.setText("—");
            lblErrAng.setText("—");
            lblErrMax.setText("—");
            lblStatut.setText("PRÊT");
            retirerNiveaux(lblErrLat);
            retirerNiveaux(lblErrAng);
        }
    }

    /** Statut global piloté par le contrôleur (badge de la carte « état du véhicule »). */
    public void setStatut(String statut) {
        lblEtat.setText(statut);
    }

    private void appliquerNiveau(Label label, double valeurAbsolue, double seuilOk, double seuilWarn) {
        retirerNiveaux(label);
        if (valeurAbsolue < seuilOk) {
            label.getStyleClass().add("value-ok");
        } else if (valeurAbsolue < seuilWarn) {
            label.getStyleClass().add("value-warn");
        } else {
            label.getStyleClass().add("value-danger");
        }
    }

    private void retirerNiveaux(Label label) {
        label.getStyleClass().removeAll("value-ok", "value-warn", "value-danger");
    }

    private String gps(double x, double y) {
        double lat = LAT0 + y / 111_320.0;
        double lon = LON0 + x / (111_320.0 * Math.cos(Math.toRadians(LAT0)));
        return String.format("%.5f, %.5f", lat, lon);
    }
}
