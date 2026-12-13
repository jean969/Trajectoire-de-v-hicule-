package com.suivi.vue;

import com.suivi.simulation.ResultatSimulation;
import com.suivi.trajectoire.ArcDeCercle;
import com.suivi.trajectoire.Segment;
import com.suivi.trajectoire.TrajectoireComposee;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * Tableau de bord sombre : barre d'outils, carte + analyse, panneau droit.
 * La logique de simulation reste dans le contrôleur : cette classe ne fait que
 * présenter et exposer les contrôles.
 */
public class FenetrePrincipale {

    private final BorderPane root = new BorderPane();
    private final SceneTrajectoire sceneTrajectoire = new SceneTrajectoire(900, 520);
    private final PanneauInfos panneauInfos = new PanneauInfos();
    private final PanneauAnalyse panneauAnalyse = new PanneauAnalyse();

    // Simulation
    private final Button btnDemarrer = new Button("▶  Démarrer");
    private final Button btnPause = new Button("⏸  Pause");
    private final Button btnReset = new Button("↺  Réinitialiser");
    private final Slider sliderVitesse = new Slider(0.5, 15.0, 5.0);
    private final ComboBox<String> comboIntegrateur = new ComboBox<>();
    private final Label lblVitesse = new Label("5.0 m/s");
    private final Label lblStatut = new Label("●  PRÊT");

    // Édition de trajectoire
    private final TextField tfNomTraj = new TextField("Parcours démo");
    private final ComboBox<String> comboType = new ComboBox<>();
    private final TextField tfLongueur = new TextField("20");
    private final TextField tfRayon = new TextField("10");
    private final TextField tfAngle = new TextField("90");
    private final ComboBox<String> comboSens = new ComboBox<>();
    private final Button btnAjouter = new Button("+  Ajouter morceau");
    private final Button btnNouvelle = new Button("Nouvelle trajectoire");
    private final Button btnSupprimerDernier = new Button("Supprimer");
    private final Button btnChargerDemo = new Button("Charger démo");
    private final Button btnEnregistrer = new Button("Sauvegarder");
    private final Button btnOuvrir = new Button("Ouvrir");
    private final ListView<String> listeMorceaux = new ListView<>();
    private final Label lblNbMorceaux = new Label("0");

    // Évite de reconstruire la liste à chaque image de simulation
    private TrajectoireComposee derniereTrajectoireListe;
    private int derniereVersionListe = Integer.MIN_VALUE;

    public FenetrePrincipale() {
        construire();
    }

    private void construire() {
        root.setTop(construireBarreSuperieure());
        root.setCenter(construireCentre());
        root.setRight(construirePanneauDroit());

        mettreAJourFormulaire();
        comboType.valueProperty().addListener((o, a, b) -> mettreAJourFormulaire());
        statutPret();
    }

    // ------------------------------------------------------------------
    // Barre supérieure
    // ------------------------------------------------------------------

    private HBox construireBarreSuperieure() {
        HBox barre = new HBox();
        barre.getStyleClass().add("toolbar");

        Region accent = new Region();
        accent.getStyleClass().add("brand-accent");
        accent.setPrefSize(4, 32);
        Label titre = new Label("TRAJECTORY LAB");
        titre.getStyleClass().add("brand-title");
        Label sousTitre = new Label("TÉLÉMÉTRIE & SIMULATION DE TRAJECTOIRES");
        sousTitre.getStyleClass().add("brand-sub");
        VBox textes = new VBox(1, titre, sousTitre);
        HBox marque = new HBox(9, accent, textes);
        marque.setAlignment(Pos.CENTER_LEFT);

        btnDemarrer.getStyleClass().add("btn-primary");
        btnDemarrer.setTooltip(new Tooltip("Démarrer ou reprendre la simulation (Espace)"));
        btnPause.getStyleClass().add("btn-warn");
        btnPause.setTooltip(new Tooltip("Mettre la simulation en pause (Espace)"));
        btnReset.getStyleClass().add("btn-ghost");
        btnReset.setTooltip(new Tooltip("Réinitialiser la simulation (R)"));

        sliderVitesse.setPrefWidth(150);
        sliderVitesse.setBlockIncrement(0.5);
        lblVitesse.getStyleClass().add("toolbar-value");
        HBox ligneVitesse = new HBox(8, sliderVitesse, lblVitesse);
        ligneVitesse.setAlignment(Pos.CENTER_LEFT);
        VBox groupeVitesse = new VBox(2, labelChamp("vP CIBLE"), ligneVitesse);

        comboIntegrateur.getItems().addAll("RK4 (recommandé)", "Euler");
        comboIntegrateur.getSelectionModel().selectFirst();
        comboIntegrateur.setPrefWidth(152);
        VBox groupeIntegrateur = new VBox(2, labelChamp("INTÉGRATEUR"), comboIntegrateur);

        sliderVitesse.valueProperty().addListener((obs, o, n) ->
                lblVitesse.setText(String.format("%.1f m/s", n.doubleValue())));

        lblStatut.getStyleClass().addAll("status-badge", "status-ready");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        barre.getChildren().addAll(
                marque,
                separateurVertical(),
                btnDemarrer, btnPause, btnReset,
                separateurVertical(),
                groupeVitesse,
                separateurVertical(),
                groupeIntegrateur,
                espace,
                lblStatut
        );
        return barre;
    }

    private Region separateurVertical() {
        Region r = new Region();
        r.getStyleClass().add("vsep");
        r.setPrefHeight(26);
        r.setMinHeight(26);
        r.setMaxHeight(26);
        return r;
    }

    // ------------------------------------------------------------------
    // Centre : carte + analyse
    // ------------------------------------------------------------------

    private VBox construireCentre() {
        VBox centre = new VBox(12);
        centre.setPadding(new Insets(12, 16, 12, 16));

        VBox carte = new VBox();
        carte.getStyleClass().add("card");
        carte.setPadding(Insets.EMPTY);

        HBox entete = new HBox(8);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.setPadding(new Insets(11, 14, 9, 14));
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        Label aide = new Label("Molette : zoom  ·  Glisser : déplacer  ·  Double-clic : recentrer");
        aide.getStyleClass().add("card-chip");
        entete.getChildren().addAll(titreCarte("CARTE DE TRAJECTOIRE", "accent-blue"), espace, aide);

        Pane support = new Pane(sceneTrajectoire) {
            @Override
            protected void layoutChildren() {
                double w = getWidth();
                double h = getHeight();
                if (w > 0 && h > 0) {
                    sceneTrajectoire.setWidth(w);
                    sceneTrajectoire.setHeight(h);
                }
            }
        };
        support.setMinHeight(300);
        Rectangle clip = new Rectangle();
        clip.setArcWidth(18);
        clip.setArcHeight(18);
        clip.widthProperty().bind(support.widthProperty());
        clip.heightProperty().bind(support.heightProperty());
        support.setClip(clip);

        VBox.setVgrow(support, Priority.ALWAYS);
        carte.getChildren().addAll(entete, support);
        VBox.setVgrow(carte, Priority.ALWAYS);

        centre.getChildren().addAll(carte, panneauAnalyse);
        return centre;
    }

    // ------------------------------------------------------------------
    // Panneau droit
    // ------------------------------------------------------------------

    private ScrollPane construirePanneauDroit() {
        VBox contenu = new VBox(12);
        contenu.setPadding(new Insets(12, 16, 12, 0));
        contenu.getChildren().addAll(panneauInfos, construireGestionnaire());

        ScrollPane scroll = new ScrollPane(contenu);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefWidth(360);
        scroll.setMinWidth(360);
        scroll.setMaxWidth(360);
        return scroll;
    }

    private VBox construireGestionnaire() {
        VBox carte = new VBox(10);
        carte.getStyleClass().add("card");

        HBox entete = new HBox(8, titreCarte("GESTIONNAIRE DE TRAJECTOIRE", "accent-amber"));
        entete.setAlignment(Pos.CENTER_LEFT);

        comboType.getItems().addAll("Segment", "Arc de cercle");
        comboType.getSelectionModel().selectFirst();
        comboSens.getItems().addAll("Gauche (+)", "Droite (-)");
        comboSens.getSelectionModel().selectFirst();

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(80);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setFillWidth(true);
        grille.getColumnConstraints().addAll(c0, c1);

        int r = 0;
        grille.add(labelChamp("NOM"), 0, r);
        tfNomTraj.setMaxWidth(Double.MAX_VALUE);
        grille.add(tfNomTraj, 1, r++);

        grille.add(labelChamp("TYPE"), 0, r);
        comboType.setMaxWidth(Double.MAX_VALUE);
        grille.add(comboType, 1, r++);

        grille.add(labelChamp("LONGUEUR (m)"), 0, r);
        tfLongueur.setMaxWidth(Double.MAX_VALUE);
        grille.add(tfLongueur, 1, r++);

        grille.add(labelChamp("RAYON (m)"), 0, r);
        tfRayon.setMaxWidth(Double.MAX_VALUE);
        grille.add(tfRayon, 1, r++);

        grille.add(labelChamp("ANGLE (°)"), 0, r);
        tfAngle.setMaxWidth(Double.MAX_VALUE);
        grille.add(tfAngle, 1, r++);

        grille.add(labelChamp("SENS"), 0, r);
        comboSens.setMaxWidth(Double.MAX_VALUE);
        grille.add(comboSens, 1, r);

        btnAjouter.getStyleClass().add("btn-accent");
        btnAjouter.setTooltip(new Tooltip("Ajouter le morceau décrit ci-dessus"));
        btnSupprimerDernier.getStyleClass().add("btn-danger");
        btnSupprimerDernier.setTooltip(new Tooltip("Supprimer le dernier morceau de la trajectoire"));
        HBox ligne1 = new HBox(8, btnAjouter, btnSupprimerDernier);
        btnAjouter.setMaxWidth(Double.MAX_VALUE);
        btnSupprimerDernier.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnAjouter, Priority.ALWAYS);
        HBox.setHgrow(btnSupprimerDernier, Priority.ALWAYS);

        btnNouvelle.getStyleClass().add("btn-ghost");
        btnChargerDemo.getStyleClass().add("btn-ghost");
        btnChargerDemo.setTooltip(new Tooltip("Recharger le parcours de démonstration"));
        HBox ligne2 = new HBox(8, btnNouvelle, btnChargerDemo);
        btnNouvelle.setMaxWidth(Double.MAX_VALUE);
        btnChargerDemo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnNouvelle, Priority.ALWAYS);
        HBox.setHgrow(btnChargerDemo, Priority.ALWAYS);

        btnEnregistrer.getStyleClass().add("btn-ghost");
        btnEnregistrer.setTooltip(new Tooltip("Enregistrer la trajectoire dans un fichier .traj"));
        btnOuvrir.getStyleClass().add("btn-ghost");
        btnOuvrir.setTooltip(new Tooltip("Charger une trajectoire depuis un fichier .traj"));
        HBox ligne3 = new HBox(8, btnEnregistrer, btnOuvrir);
        btnEnregistrer.setMaxWidth(Double.MAX_VALUE);
        btnOuvrir.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnEnregistrer, Priority.ALWAYS);
        HBox.setHgrow(btnOuvrir, Priority.ALWAYS);

        Label titreListe = new Label("MORCEAUX");
        titreListe.getStyleClass().add("field-label");
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        lblNbMorceaux.getStyleClass().add("card-chip");
        HBox enteteListe = new HBox(8, titreListe, espace, lblNbMorceaux);
        enteteListe.setAlignment(Pos.CENTER_LEFT);

        listeMorceaux.setPrefHeight(150);
        listeMorceaux.setMinHeight(120);

        carte.getChildren().addAll(entete, grille, ligne1, ligne2, ligne3, enteteListe, listeMorceaux);
        return carte;
    }

    // ------------------------------------------------------------------
    // Utilitaires UI
    // ------------------------------------------------------------------

    private Label labelChamp(String texte) {
        Label l = new Label(texte);
        l.getStyleClass().add("field-label");
        return l;
    }

    private HBox titreCarte(String texte, String styleAccent) {
        Region barre = new Region();
        barre.getStyleClass().add(styleAccent);
        Label label = new Label(texte);
        label.getStyleClass().add("card-title");
        HBox boite = new HBox(8, barre, label);
        boite.setAlignment(Pos.CENTER_LEFT);
        return boite;
    }

    private void mettreAJourFormulaire() {
        boolean arc = "Arc de cercle".equals(comboType.getValue());
        tfLongueur.setDisable(arc);
        tfRayon.setDisable(!arc);
        tfAngle.setDisable(!arc);
        comboSens.setDisable(!arc);
    }

    // ------------------------------------------------------------------
    // Mise à jour
    // ------------------------------------------------------------------

    public void afficher(TrajectoireComposee trajectoire, ResultatSimulation resultat,
                         EtatVehicule etat, ParametresVehicule params) {
        sceneTrajectoire.setDonnees(trajectoire, resultat, etat, params);
        panneauInfos.maj(etat, resultat, params);
        panneauAnalyse.maj(resultat);
        rafraichirListeSiNecessaire(trajectoire);
    }

    private void rafraichirListeSiNecessaire(TrajectoireComposee trajectoire) {
        int version = trajectoire == null ? Integer.MIN_VALUE : trajectoire.getVersion();
        if (trajectoire == derniereTrajectoireListe && version == derniereVersionListe) {
            return;
        }
        rafraichirListe(trajectoire);
    }

    public void rafraichirListe(TrajectoireComposee trajectoire) {
        int selection = listeMorceaux.getSelectionModel().getSelectedIndex();
        listeMorceaux.getItems().clear();
        derniereTrajectoireListe = trajectoire;
        derniereVersionListe = trajectoire == null ? Integer.MIN_VALUE : trajectoire.getVersion();
        if (trajectoire == null) {
            lblNbMorceaux.setText("0");
            return;
        }
        int i = 1;
        for (var m : trajectoire.getMorceaux()) {
            if (m instanceof Segment s) {
                listeMorceaux.getItems().add(i++ + ". Segment   L = " + fmt(s.longueur()) + " m");
            } else if (m instanceof ArcDeCercle a) {
                listeMorceaux.getItems().add(i++ + ". Arc   R = " + fmt(a.getRayon())
                        + " m · angle = " + fmt(Math.toDegrees(a.getAngle())) + "°");
            } else {
                listeMorceaux.getItems().add(i++ + ". " + m.getNom() + " (L = " + fmt(m.longueur()) + " m)");
            }
        }
        lblNbMorceaux.setText(String.valueOf(trajectoire.getMorceaux().size()));
        if (selection >= 0 && selection < listeMorceaux.getItems().size()) {
            listeMorceaux.getSelectionModel().select(selection);
        }
    }

    private String fmt(double v) { return String.format("%.2f", v); }

    public void recentrerCarte() {
        sceneTrajectoire.recentrer();
    }

    public void statutPret() {
        appliquerStatut("●  PRÊT", "PRÊT", "status-ready");
    }

    public void statutEnCours() {
        appliquerStatut("●  SIMULATION EN COURS", "EN COURS", "status-running");
    }

    public void statutPause() {
        appliquerStatut("●  EN PAUSE", "EN PAUSE", "status-paused");
    }

    public void statutTermine() {
        appliquerStatut("●  TERMINÉ", "TERMINÉ", "status-done");
    }

    private void appliquerStatut(String texte, String textePanneau, String style) {
        lblStatut.setText(texte);
        lblStatut.getStyleClass().removeAll("status-ready", "status-running", "status-paused", "status-done");
        lblStatut.getStyleClass().add(style);
        panneauInfos.setStatut(textePanneau);
    }

    // ------------------------------------------------------------------
    // Accesseurs utilisés par le contrôleur
    // ------------------------------------------------------------------

    public Parent getRoot() { return root; }
    public SceneTrajectoire getSceneTrajectoire() { return sceneTrajectoire; }
    public PanneauInfos getPanneauInfos() { return panneauInfos; }
    public Button getBtnDemarrer() { return btnDemarrer; }
    public Button getBtnPause() { return btnPause; }
    public Button getBtnReset() { return btnReset; }
    public Slider getSliderVitesse() { return sliderVitesse; }
    public ComboBox<String> getComboIntegrateur() { return comboIntegrateur; }
    public TextField getTfNomTraj() { return tfNomTraj; }
    public ComboBox<String> getComboType() { return comboType; }
    public TextField getTfLongueur() { return tfLongueur; }
    public TextField getTfRayon() { return tfRayon; }
    public TextField getTfAngle() { return tfAngle; }
    public ComboBox<String> getComboSens() { return comboSens; }
    public Button getBtnAjouter() { return btnAjouter; }
    public Button getBtnNouvelle() { return btnNouvelle; }
    public Button getBtnSupprimerDernier() { return btnSupprimerDernier; }
    public Button getBtnChargerDemo() { return btnChargerDemo; }
    public Button getBtnEnregistrer() { return btnEnregistrer; }
    public Button getBtnOuvrir() { return btnOuvrir; }
    public ListView<String> getListeMorceaux() { return listeMorceaux; }
    public PanneauAnalyse getPanneauAnalyse() { return panneauAnalyse; }
}
