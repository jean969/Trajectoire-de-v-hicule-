package com.suivi;

import com.suivi.controleur.ControleurSimulation;
import com.suivi.vue.FenetrePrincipale;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        FenetrePrincipale fenetre = new FenetrePrincipale();
        ControleurSimulation controleur = new ControleurSimulation(fenetre);
        controleur.initialiser();

        Scene scene = new Scene(fenetre.getRoot(), 1440, 900);
        scene.setFill(Color.web("#0F172A"));

        var css = App.class.getResource("/styles.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        // Raccourcis : Espace = démarrer/pause, R = réinitialiser
        scene.setOnKeyPressed(e -> {
            if (scene.getFocusOwner() instanceof TextInputControl) return;
            if (e.getCode() == KeyCode.SPACE) {
                controleur.basculer();
                e.consume();
            } else if (e.getCode() == KeyCode.R) {
                controleur.reinitialiser();
                e.consume();
            }
        });

        stage.setTitle("TRAJECTORY LAB · Suivi de trajectoire d'un véhicule");
        stage.setMinWidth(1280);
        stage.setMinHeight(780);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
