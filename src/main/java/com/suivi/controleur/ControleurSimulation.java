package com.suivi.controleur;

import com.suivi.commande.LoiCommandeReference;
import com.suivi.persistance.EcrivainTrajectoire;
import com.suivi.persistance.ExportateurCSV;
import com.suivi.persistance.LecteurTrajectoire;
import com.suivi.simulation.Echantillon;
import com.suivi.simulation.Integrateur;
import com.suivi.simulation.IntegrateurEuler;
import com.suivi.simulation.IntegrateurRK4;
import com.suivi.simulation.ResultatSimulation;
import com.suivi.simulation.Simulateur;
import com.suivi.simulation.StatistiquesSuivi;
import com.suivi.trajectoire.ArcDeCercle;
import com.suivi.trajectoire.PointTrajectoire;
import com.suivi.trajectoire.Segment;
import com.suivi.trajectoire.TrajectoireComposee;
import com.suivi.validation.ValidateurSaisie;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;
import com.suivi.vehicule.Vehicule;
import com.suivi.vue.FenetrePrincipale;
import javafx.animation.AnimationTimer;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Alert;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class ControleurSimulation {

    private static final double DT = 0.02;
    private static final int MAX_PAS_PAR_TRAME = 200;
    /** Plafond du temps rattrapé après une frame longue (fenêtre déplacée, etc.). */
    private static final double TEMPS_MAX_TRAME = 0.25;

    private final FenetrePrincipale vue;
    private final ParametresVehicule params = ParametresVehicule.defaut();
    private final EcrivainTrajectoire ecrivain = new EcrivainTrajectoire();
    private final LecteurTrajectoire lecteur = new LecteurTrajectoire();
    private final ExportateurCSV exportateurCsv = new ExportateurCSV();

    private TrajectoireComposee trajectoire;
    private Simulateur simulateur;
    private AnimationTimer timer;
    private boolean enCours = false;
    private long dernierNanos = -1;
    private double accumulation;
    private Path dernierDossier;

    public ControleurSimulation(FenetrePrincipale vue) {
        this.vue = vue;
    }

    public void initialiser() {
        trajectoire = creerTrajectoireDemo();
        vue.getTfNomTraj().setText(trajectoire.getNom());
        construireSimulateur();
        brancherEvenements();
        rafraichirVue();
    }

    private void construireSimulateur() {
        PointTrajectoire p0 = trajectoire.pointDepart();
        EtatVehicule etat = new EtatVehicule(p0.x(), p0.y(), p0.theta());
        Vehicule vehicule = new Vehicule(params, etat);
        Integrateur integrateur = choisirIntegrateur();
        double vP = vue.getSliderVitesse().getValue();
        simulateur = new Simulateur(vehicule, trajectoire, new LoiCommandeReference(), integrateur, DT, vP);
    }

    private Integrateur choisirIntegrateur() {
        String sel = vue.getComboIntegrateur().getValue();
        if (sel != null && sel.contains("Euler")) return new IntegrateurEuler();
        return new IntegrateurRK4();
    }

    private void brancherEvenements() {
        vue.getBtnDemarrer().setOnAction(e -> demarrer());
        vue.getBtnPause().setOnAction(e -> pause());
        vue.getBtnReset().setOnAction(e -> reset());
        vue.getBtnChargerDemo().setOnAction(e -> {
            pause();
            trajectoire = creerTrajectoireDemo();
            vue.getTfNomTraj().setText(trajectoire.getNom());
            construireSimulateur();
            rafraichirVue();
            vue.statutPret();
        });
        vue.getBtnNouvelle().setOnAction(e -> {
            pause();
            String nom = vue.getTfNomTraj().getText().trim();
            if (nom.isEmpty()) nom = "Nouvelle trajectoire";
            trajectoire = new TrajectoireComposee(nom);
            // Segment initial pour disposer d'un point de départ défini
            trajectoire.ajouter(new Segment("Segment 1", 0, 0, 0, 10));
            construireSimulateur();
            rafraichirVue();
            vue.statutPret();
        });
        vue.getBtnAjouter().setOnAction(e -> ajouterMorceau());
        vue.getBtnSupprimerDernier().setOnAction(e -> supprimerDernier());
        vue.getBtnEnregistrer().setOnAction(e -> sauvegarder());
        vue.getBtnOuvrir().setOnAction(e -> ouvrir());
        vue.getPanneauAnalyse().getBtnExportCsv().setOnAction(e -> exporterCsv());
        vue.getPanneauAnalyse().getBtnExportPng().setOnAction(e -> exporterPng());
        vue.getPanneauAnalyse().getBtnComparer().setOnAction(e -> comparerIntegrateurs());

        vue.getListeMorceaux().getSelectionModel().selectedIndexProperty().addListener(
                (obs, ancien, nouveau) -> vue.getSceneTrajectoire()
                        .setMorceauSelectionne(nouveau == null ? -1 : nouveau.intValue()));

        vue.getSliderVitesse().valueProperty().addListener((obs, o, n) -> {
            if (simulateur != null) simulateur.setvPConsigne(n.doubleValue());
        });
        vue.getComboIntegrateur().valueProperty().addListener((obs, o, n) -> {
            if (simulateur != null) simulateur.setIntegrateur(choisirIntegrateur());
        });
    }

    // ------------------------------------------------------------------
    // Simulation
    // ------------------------------------------------------------------

    private void demarrer() {
        if (simulateur == null || simulateur.isTermine()) {
            construireSimulateur();
        }
        simulateur.setvPConsigne(vue.getSliderVitesse().getValue());
        simulateur.setIntegrateur(choisirIntegrateur());
        if (enCours) return;
        enCours = true;
        vue.statutEnCours();
        dernierNanos = -1;
        accumulation = 0;
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (!enCours) {
                    stop();
                    return;
                }
                if (dernierNanos < 0) {
                    dernierNanos = now;
                    return;
                }

                double elapsed = Math.min((now - dernierNanos) / 1_000_000_000.0, TEMPS_MAX_TRAME);
                dernierNanos = now;
                accumulation += elapsed;

                double dt = simulateur.getDt();
                int pasFaits = 0;
                while (accumulation >= dt && pasFaits < MAX_PAS_PAR_TRAME && !simulateur.isTermine()) {
                    simulateur.pas();
                    accumulation -= dt;
                    pasFaits++;
                }
                // Trop de retard : on abandonne le reliquat pour ne pas figer l'UI.
                if (pasFaits == MAX_PAS_PAR_TRAME) {
                    accumulation = 0;
                }

                if (pasFaits > 0 || simulateur.isTermine()) {
                    rafraichirVue();
                }

                if (simulateur.isTermine()) {
                    enCours = false;
                    if (timer != null) {
                        timer.stop();
                        timer = null;
                    }
                    rafraichirVue();
                    vue.statutTermine();
                }
            }
        };
        timer.start();
    }

    private void pause() {
        enCours = false;
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        if (simulateur != null) {
            rafraichirVue();
        }
        vue.statutPause();
    }

    private void reset() {
        pause();
        construireSimulateur();
        rafraichirVue();
        vue.statutPret();
    }

    /** Bascule démarrer/pause (raccourci Espace). */
    public void basculer() {
        if (enCours) pause(); else demarrer();
    }

    /** Réinitialise la simulation (raccourci R). */
    public void reinitialiser() {
        reset();
    }

    // ------------------------------------------------------------------
    // Édition de trajectoire
    // ------------------------------------------------------------------

    private void ajouterMorceau() {
        pause();
        try {
            String type = vue.getComboType().getValue();
            if (trajectoire == null) {
                String nom = vue.getTfNomTraj().getText().trim();
                trajectoire = new TrajectoireComposee(nom.isEmpty() ? "Trajectoire" : nom);
            }

            if ("Arc de cercle".equals(type)) {
                double rayon = ValidateurSaisie.rayon(vue.getTfRayon().getText());
                double angleDeg = ValidateurSaisie.angleDegres(vue.getTfAngle().getText());
                boolean gauche = !"Droite (-)".equals(vue.getComboSens().getValue());
                double angle = Math.toRadians(angleDeg) * (gauche ? 1.0 : -1.0);

                if (rayon < params.rayonBraquageMin()) {
                    alerte("Rayon trop petit", String.format(
                            "Le rayon minimal pour un braquage de %.1f° est %.2f m.",
                            Math.toDegrees(params.getDeltaMax()), params.rayonBraquageMin()));
                    return;
                }
                PointTrajectoire depart = pointAjout();
                trajectoire.ajouter(new ArcDeCercle("Arc", depart.x(), depart.y(),
                        depart.theta(), rayon, angle));
            } else {
                double longueur = ValidateurSaisie.longueur(vue.getTfLongueur().getText());
                PointTrajectoire depart = pointAjout();
                trajectoire.ajouter(new Segment("Segment", depart.x(), depart.y(),
                        depart.theta(), longueur));
            }

            trajectoire.recalculerChainage();
            construireSimulateur();
            rafraichirVue();
            vue.statutPret();
        } catch (IllegalArgumentException ex) {
            alerte("Paramètre invalide", ex.getMessage());
        }
    }

    private void supprimerDernier() {
        pause();
        if (trajectoire == null || trajectoire.getMorceaux().isEmpty()) return;
        trajectoire.supprimer(trajectoire.getMorceaux().size() - 1);
        if (trajectoire.getMorceaux().isEmpty()) {
            trajectoire.ajouter(new Segment("Segment 1", 0, 0, 0, 10));
        }
        trajectoire.recalculerChainage();
        construireSimulateur();
        rafraichirVue();
        vue.statutPret();
    }

    private PointTrajectoire pointAjout() {
        if (trajectoire == null || trajectoire.getMorceaux().isEmpty()) {
            return new PointTrajectoire(0, 0, 0, 0, 0);
        }
        return trajectoire.pointFin();
    }

    // ------------------------------------------------------------------
    // Persistance / export
    // ------------------------------------------------------------------

    private void sauvegarder() {
        if (trajectoire == null) return;
        File fichier = selecteur("Sauvegarder la trajectoire", "Trajectoire (*.traj)", "*.traj")
                .showSaveDialog(fenetre());
        if (fichier == null) return;

        Path chemin = avecExtension(fichier.toPath(), ".traj");
        try {
            ecrivain.ecrire(trajectoire, chemin);
            retenirDossier(chemin);
        } catch (IOException ex) {
            alerte("Sauvegarde impossible", ex.getMessage());
        }
    }

    private void ouvrir() {
        File fichier = selecteur("Charger une trajectoire", "Trajectoire (*.traj)", "*.traj")
                .showOpenDialog(fenetre());
        if (fichier == null) return;

        try {
            TrajectoireComposee chargee = lecteur.lire(fichier.toPath());
            pause();
            trajectoire = chargee;
            vue.getTfNomTraj().setText(chargee.getNom());
            construireSimulateur();
            rafraichirVue();
            vue.statutPret();
            retenirDossier(fichier.toPath());
        } catch (IOException | IllegalArgumentException ex) {
            alerte("Chargement impossible", ex.getMessage());
        }
    }

    private void exporterCsv() {
        if (simulateur == null || simulateur.getResultat().getEchantillons().isEmpty()) {
            alerte("Export impossible", "Lancez d'abord une simulation pour générer des données.");
            return;
        }
        File fichier = selecteur("Exporter les erreurs", "Fichier CSV (*.csv)", "*.csv")
                .showSaveDialog(fenetre());
        if (fichier == null) return;

        Path chemin = avecExtension(fichier.toPath(), ".csv");
        try {
            exportateurCsv.ecrire(simulateur.getResultat(), chemin);
            retenirDossier(chemin);
        } catch (IOException ex) {
            alerte("Export impossible", ex.getMessage());
        }
    }

    private void exporterPng() {
        File fichier = selecteur("Enregistrer la capture", "Image PNG (*.png)", "*.png")
                .showSaveDialog(fenetre());
        if (fichier == null) return;

        Path chemin = avecExtension(fichier.toPath(), ".png");
        try {
            SnapshotParameters parametres = new SnapshotParameters();
            parametres.setFill(Color.web("#0F172A"));
            WritableImage image = vue.getPanneauAnalyse().snapshot(parametres, null);
            if (!ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", chemin.toFile())) {
                throw new IOException("Format PNG non disponible");
            }
            retenirDossier(chemin);
        } catch (IOException ex) {
            alerte("Capture impossible", ex.getMessage());
        }
    }

    private FileChooser selecteur(String titre, String description, String extension) {
        FileChooser fc = new FileChooser();
        fc.setTitle(titre);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(description, extension));
        if (dernierDossier != null && Files.isDirectory(dernierDossier)) {
            fc.setInitialDirectory(dernierDossier.toFile());
        }
        return fc;
    }

    private void retenirDossier(Path chemin) {
        dernierDossier = chemin.toAbsolutePath().getParent();
    }

    private static Path avecExtension(Path chemin, String extension) {
        String nom = chemin.getFileName().toString();
        if (nom.toLowerCase(Locale.ROOT).endsWith(extension)) return chemin;
        return chemin.resolveSibling(nom + extension);
    }

    private javafx.stage.Window fenetre() {
        return vue.getRoot().getScene() == null ? null : vue.getRoot().getScene().getWindow();
    }

    // ------------------------------------------------------------------
    // Comparaison des intégrateurs (lecture seule sur la trajectoire)
    // ------------------------------------------------------------------

    private void comparerIntegrateurs() {
        if (trajectoire == null || trajectoire.estVide()) {
            alerte("Comparaison impossible", "Ajoutez au moins un morceau de trajectoire.");
            return;
        }
        double vP = vue.getSliderVitesse().getValue();
        try {
            Metriques euler = metriques(simulerAvec(new IntegrateurEuler(), vP));
            Metriques rk4 = metriques(simulerAvec(new IntegrateurRK4(), vP));

            String texte = String.format(Locale.FRANCE,
                    "Trajectoire « %s » — vP = %.1f m/s%n%n"
                            + "Métrique                 Euler          RK4%n"
                            + "Erreur lat. moyenne   %9.5f m  %9.5f m%n"
                            + "Erreur lat. maximum   %9.5f m  %9.5f m%n"
                            + "Erreur lat. RMS       %9.5f m  %9.5f m%n"
                            + "Erreur ang. moyenne   %9.3f °  %9.3f °%n"
                            + "Erreur ang. maximum   %9.3f °  %9.3f °%n"
                            + "Erreur ang. RMS       %9.3f °  %9.3f °%n"
                            + "Échantillons          %9d    %9d",
                    trajectoire.getNom(), vP,
                    euler.moyenneLat(), rk4.moyenneLat(),
                    euler.maxLat(), rk4.maxLat(),
                    euler.rmsLat(), rk4.rmsLat(),
                    euler.moyenneAng(), rk4.moyenneAng(),
                    euler.maxAng(), rk4.maxAng(),
                    euler.rmsAng(), rk4.rmsAng(),
                    euler.nombre(), rk4.nombre());

            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle("Comparaison RK4 / Euler");
            a.setHeaderText("Précision des intégrateurs");
            a.setContentText(texte);
            a.getDialogPane().setStyle("-fx-font-family: 'Consolas';");
            a.getDialogPane().setMinWidth(560);
            a.setResizable(true);
            a.showAndWait();
        } catch (RuntimeException ex) {
            alerte("Comparaison impossible", ex.getMessage());
        }
    }

    private ResultatSimulation simulerAvec(Integrateur integrateur, double vP) {
        PointTrajectoire p0 = trajectoire.pointDepart();
        Vehicule vehicule = new Vehicule(params, new EtatVehicule(p0.x(), p0.y(), p0.theta()));
        Simulateur sim = new Simulateur(vehicule, trajectoire,
                new LoiCommandeReference(), integrateur, DT, vP);
        return sim.simulerComplet();
    }

    private static Metriques metriques(ResultatSimulation resultat) {
        StatistiquesSuivi stats = resultat.getStatistiques();
        List<Echantillon> echantillons = resultat.getEchantillons();
        double sommeLat2 = 0;
        double sommeAng2 = 0;
        for (Echantillon e : echantillons) {
            sommeLat2 += e.erreurLaterale() * e.erreurLaterale();
            double angle = Math.toDegrees(e.erreurOrientation());
            sommeAng2 += angle * angle;
        }
        int n = Math.max(1, echantillons.size());
        return new Metriques(
                stats.getErreurLateraleMoyenne(),
                stats.getErreurLateraleMax(),
                Math.sqrt(sommeLat2 / n),
                stats.getErreurOrientationMoyenne(),
                Math.toDegrees(maxOrientation(resultat)),
                Math.sqrt(sommeAng2 / n),
                echantillons.size());
    }

    private static double maxOrientation(ResultatSimulation resultat) {
        double max = 0;
        for (Echantillon e : resultat.getEchantillons()) {
            max = Math.max(max, Math.abs(e.erreurOrientation()));
        }
        return max;
    }

    private record Metriques(double moyenneLat, double maxLat, double rmsLat,
                             double moyenneAng, double maxAng, double rmsAng, int nombre) {
    }

    // ------------------------------------------------------------------
    // Mise à jour
    // ------------------------------------------------------------------

    private void rafraichirVue() {
        EtatVehicule etat = simulateur != null ? simulateur.getVehicule().getEtat() : null;
        vue.afficher(trajectoire, simulateur != null ? simulateur.getResultat() : null, etat, params);
    }

    private void alerte(String titre, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING);
        a.setTitle(titre);
        a.setHeaderText(titre);
        a.setContentText(msg);
        a.showAndWait();
    }

    public static TrajectoireComposee creerTrajectoireDemo() {
        // Parcours de démonstration : ligne droite, virage gauche, ligne, virage droite, ligne
        TrajectoireComposee t = new TrajectoireComposee("Parcours démo");
        double x = 0, y = 0, theta = 0;
        t.ajouter(new Segment("Ligne 1", x, y, theta, 30));

        PointTrajectoire fin1 = t.pointFin();
        t.ajouter(new ArcDeCercle("Virage gauche", fin1.x(), fin1.y(), fin1.theta(), 12, Math.toRadians(90)));

        PointTrajectoire fin2 = t.pointFin();
        t.ajouter(new Segment("Ligne 2", fin2.x(), fin2.y(), fin2.theta(), 20));

        PointTrajectoire fin3 = t.pointFin();
        t.ajouter(new ArcDeCercle("Virage droite", fin3.x(), fin3.y(), fin3.theta(), 12, Math.toRadians(-90)));

        PointTrajectoire fin4 = t.pointFin();
        t.ajouter(new Segment("Ligne 3", fin4.x(), fin4.y(), fin4.theta(), 25));

        t.recalculerChainage();
        return t;
    }
}
