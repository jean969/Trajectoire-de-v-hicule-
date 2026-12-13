package com.suivi.vue;

import com.suivi.simulation.Echantillon;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Graphique temporel sombre à une série, sans symboles ni animation.
 * Utilisé pour les erreurs latérale et d'orientation.
 *
 * <p>La mise à jour est ignorée lorsque la liste d'échantillons n'a pas changé,
 * et l'ensemble des points est remplacé en une seule opération pour limiter le
 * travail de rendu.</p>
 */
public class GraphiqueSerie extends LineChart<Number, Number> {

    private static final int MAX_POINTS = 420;
    private final XYChart.Series<Number, Number> serie = new XYChart.Series<>();

    private List<Echantillon> derniersEchantillons;
    private int derniereTaille = -1;

    public GraphiqueSerie() {
        super(new NumberAxis(), new NumberAxis());
        setAnimated(false);
        setCreateSymbols(false);
        setLegendVisible(false);
        setAlternativeColumnFillVisible(false);
        setAlternativeRowFillVisible(false);
        setVerticalGridLinesVisible(false);
        setHorizontalGridLinesVisible(true);
        setVerticalZeroLineVisible(false);
        setHorizontalZeroLineVisible(true);
        setFocusTraversable(false);
        setMinHeight(92);
        setPrefHeight(118);
        getStyleClass().add("chart-dark");

        NumberAxis x = (NumberAxis) getXAxis();
        x.setForceZeroInRange(false);
        x.setMinorTickCount(0);
        x.setLabel("t (s)");

        NumberAxis y = (NumberAxis) getYAxis();
        y.setForceZeroInRange(false);
        y.setMinorTickCount(0);

        getData().add(serie);
    }

    public void maj(List<Echantillon> echantillons, ToDoubleFunction<Echantillon> extracteur) {
        List<Echantillon> liste = echantillons == null ? List.of() : echantillons;
        int n = liste.size();
        if (liste == derniersEchantillons && n == derniereTaille) {
            return;
        }

        List<XYChart.Data<Number, Number>> points = new ArrayList<>(Math.min(n, MAX_POINTS) + 1);
        if (n > 0) {
            int pas = Math.max(1, n / MAX_POINTS);
            for (int i = 0; i < n; i += pas) {
                Echantillon e = liste.get(i);
                points.add(new XYChart.Data<>(e.temps(), extracteur.applyAsDouble(e)));
            }
            if ((n - 1) % pas != 0) {
                Echantillon dernier = liste.get(n - 1);
                points.add(new XYChart.Data<>(dernier.temps(), extracteur.applyAsDouble(dernier)));
            }
        }

        serie.getData().setAll(points);
        derniersEchantillons = liste;
        derniereTaille = n;
    }
}
