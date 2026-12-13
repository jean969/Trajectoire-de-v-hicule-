package com.suivi.vue;

import com.suivi.simulation.Echantillon;
import com.suivi.simulation.ResultatSimulation;
import com.suivi.trajectoire.PointTrajectoire;
import com.suivi.trajectoire.Trajectoire;
import com.suivi.trajectoire.TrajectoireComposee;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.transform.Affine;

import java.util.ArrayList;
import java.util.List;

/**
 * Carte sombre « télémétrique » : grille métrique, trajectoire de référence,
 * trace réelle, véhicule orienté et point P. Zoom molette + déplacement souris.
 * Aucune donnée de simulation n'est calculée ici : uniquement de l'affichage.
 */
public class SceneTrajectoire extends Canvas {

    private static final double PADDING = 46.0;

    private static final Color BG_TOP = Color.web("#0B1220");
    private static final Color BG_BOTTOM = Color.web("#0E1729");
    private static final Color GRID_MINOR = Color.rgb(51, 65, 85, 0.28);
    private static final Color GRID_MAJOR = Color.rgb(51, 65, 85, 0.62);
    private static final Color GRID_LABEL = Color.web("#64748B");
    private static final Color AXIS = Color.rgb(56, 189, 248, 0.20);
    private static final Color REF_BLUE = Color.web("#38BDF8");
    private static final Color TRACE_GREEN = Color.web("#10B981");
    private static final Color END_AMBER = Color.web("#F59E0B");
    private static final Color TEXT = Color.web("#94A3B8");
    private static final Color TEXT_MUTED = Color.web("#64748B");

    private Trajectoire trajectoire;
    private ResultatSimulation resultat;
    private EtatVehicule etatVehicule;
    private ParametresVehicule parametres;

    // Cache géométrique (évite de rééchantillonner à chaque image)
    private Trajectoire cacheTrajectoire;
    private int cacheVersion = Integer.MIN_VALUE;
    private double cacheLongueur = -1;
    private List<double[]> pointsReference = List.of();
    private Bounds bounds = new Bounds(-10, -10, 10, 10);

    // Morceau sélectionné dans le gestionnaire (surligné sur la carte)
    private int morceauSelectionne = -1;
    private long dernierDessinSouris;

    // Vue
    private double zoom = 1.0;
    private double panX = 0;
    private double panY = 0;
    private boolean dragging;
    private double lastX;
    private double lastY;
    private boolean sourisDansCarte;
    private double sourisX;
    private double sourisY;

    // Contexte de dessin courant
    private double curScale = 1;
    private double curMidX;
    private double curMidY;

    public SceneTrajectoire(double width, double height) {
        super(width, height);
        widthProperty().addListener((o, a, b) -> dessiner());
        heightProperty().addListener((o, a, b) -> dessiner());
        setCursor(Cursor.OPEN_HAND);
        brancherInteractions();
    }

    @Override public boolean isResizable() { return true; }
    @Override public double prefWidth(double height) { return getWidth(); }
    @Override public double prefHeight(double width) { return getHeight(); }
    @Override public double minWidth(double height) { return 200; }
    @Override public double minHeight(double width) { return 200; }
    @Override public double maxWidth(double height) { return Double.MAX_VALUE; }
    @Override public double maxHeight(double width) { return Double.MAX_VALUE; }

    @Override public void resize(double width, double height) {
        if (!widthProperty().isBound()) setWidth(width);
        if (!heightProperty().isBound()) setHeight(height);
    }

    private void brancherInteractions() {
        setOnMousePressed(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                dragging = true;
                lastX = e.getX();
                lastY = e.getY();
                setCursor(Cursor.CLOSED_HAND);
            }
        });
        setOnMouseDragged(e -> {
            if (!dragging) return;
            panX += e.getX() - lastX;
            panY += e.getY() - lastY;
            lastX = e.getX();
            lastY = e.getY();
            dessiner();
        });
        setOnMouseReleased(e -> {
            dragging = false;
            setCursor(Cursor.OPEN_HAND);
        });
        setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                recentrer();
            }
        });
        setOnScroll(e -> {
            if (e.getDeltaY() == 0) return;
            double w = getWidth();
            double h = getHeight();
            double mx = e.getX() - w / 2.0;
            double my = e.getY() - h / 2.0;
            double facteur = Math.pow(1.0016, e.getDeltaY());
            double nouveau = Math.max(0.30, Math.min(12.0, zoom * facteur));
            double ratio = nouveau / zoom;
            panX = mx - (mx - panX) * ratio;
            panY = my - (my - panY) * ratio;
            zoom = nouveau;
            dessiner();
            e.consume();
        });
        setOnMouseMoved(e -> {
            sourisDansCarte = true;
            sourisX = e.getX();
            sourisY = e.getY();
            // Limite le redraw du HUD à ~30 Hz : le survol ne doit pas saturer le rendu.
            long maintenant = System.nanoTime();
            if (maintenant - dernierDessinSouris >= 33_000_000L) {
                dernierDessinSouris = maintenant;
                dessiner();
            }
        });
        setOnMouseExited(e -> {
            sourisDansCarte = false;
            dessiner();
        });
    }

    public void setDonnees(Trajectoire trajectoire, ResultatSimulation resultat,
                           EtatVehicule etat, ParametresVehicule params) {
        boolean nouvelle = trajectoire != this.trajectoire;
        this.trajectoire = trajectoire;
        this.resultat = resultat;
        this.etatVehicule = etat;
        this.parametres = params;
        if (nouvelle) {
            invaliderCache();
            recentrer();
        }
        dessiner();
    }

    public void recentrer() {
        zoom = 1.0;
        panX = 0;
        panY = 0;
        dessiner();
    }

    public void invaliderCache() {
        cacheTrajectoire = null;
        cacheVersion = Integer.MIN_VALUE;
        cacheLongueur = -1;
        pointsReference = List.of();
    }

    /** Surligne un morceau de la trajectoire (-1 pour désactiver). */
    public void setMorceauSelectionne(int index) {
        this.morceauSelectionne = index;
        dessiner();
    }

    // ------------------------------------------------------------------
    // Dessin
    // ------------------------------------------------------------------

    public void dessiner() {
        GraphicsContext g = getGraphicsContext2D();
        double w = getWidth();
        double h = getHeight();

        g.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, BG_TOP), new Stop(1, BG_BOTTOM)));
        g.fillRect(0, 0, w, h);

        if (w < 20 || h < 20) return;

        majCache();
        curMidX = bounds.milieuX();
        curMidY = bounds.milieuY();
        curScale = Math.max(1e-4, echelleDeBase(w, h) * zoom);

        dessinerGrille(g, w, h);

        if (trajectoire == null || pointsReference.isEmpty()) {
            dessinerEtatVide(g, w, h);
            return;
        }

        dessinerReference(g);
        dessinerTrace(g);
        dessinerSelection(g);
        if (etatVehicule != null && parametres != null) {
            dessinerVehicule(g, etatVehicule, parametres);
        }
        dessinerHud(g, w, h);
    }

    private void dessinerGrille(GraphicsContext g, double w, double h) {
        double pasMajeur = pasJoli(72.0 / curScale);
        double pasMineur = pasMajeur / 5.0;

        double gauche = mondeX(0);
        double droite = mondeX(w);
        double haut = mondeY(0);
        double bas = mondeY(h);

        g.setLineWidth(1);

        // Grille fine
        g.setStroke(GRID_MINOR);
        int garde = 0;
        for (double x = Math.floor(gauche / pasMineur) * pasMineur; x <= droite && garde < 400; x += pasMineur, garde++) {
            double px = sx(x);
            g.strokeLine(px, 0, px, h);
        }
        garde = 0;
        for (double y = Math.floor(bas / pasMineur) * pasMineur; y <= haut && garde < 400; y += pasMineur, garde++) {
            double py = sy(y);
            g.strokeLine(0, py, w, py);
        }

        // Grille principale
        g.setStroke(GRID_MAJOR);
        garde = 0;
        for (double x = Math.floor(gauche / pasMajeur) * pasMajeur; x <= droite && garde < 200; x += pasMajeur, garde++) {
            double px = sx(x);
            g.strokeLine(px, 0, px, h);
        }
        garde = 0;
        for (double y = Math.floor(bas / pasMajeur) * pasMajeur; y <= haut && garde < 200; y += pasMajeur, garde++) {
            double py = sy(y);
            g.strokeLine(0, py, w, py);
        }

        // Axes x / y
        g.setStroke(AXIS);
        g.setLineWidth(1.3);
        double ox = sx(0);
        double oy = sy(0);
        if (ox >= 0 && ox <= w) g.strokeLine(ox, 0, ox, h);
        if (oy >= 0 && oy <= h) g.strokeLine(0, oy, w, oy);

        // Graduations
        g.setFill(GRID_LABEL);
        g.setFont(Font.font("Consolas", 9.5));
        garde = 0;
        for (double x = Math.floor(gauche / pasMajeur) * pasMajeur; x <= droite && garde < 200; x += pasMajeur, garde++) {
            double px = sx(x);
            g.fillText(formatCoord(x, pasMajeur), px + 4, h - 12);
        }
        garde = 0;
        for (double y = Math.floor(bas / pasMajeur) * pasMajeur; y <= haut && garde < 200; y += pasMajeur, garde++) {
            double py = sy(y);
            g.fillText(formatCoord(y, pasMajeur), 8, py - 4);
        }
    }

    private void dessinerReference(GraphicsContext g) {
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);

        // halo
        g.setStroke(Color.rgb(56, 189, 248, 0.12));
        g.setLineWidth(10);
        tracerPolyligne(g, pointsReference);

        g.setStroke(Color.rgb(56, 189, 248, 0.28));
        g.setLineWidth(5);
        tracerPolyligne(g, pointsReference);

        g.setStroke(REF_BLUE);
        g.setLineWidth(2.2);
        tracerPolyligne(g, pointsReference);

        // Départ (bleu)
        double[] p0 = pointsReference.get(0);
        double x0 = sx(p0[0]);
        double y0 = sy(p0[1]);
        g.setFill(Color.rgb(56, 189, 248, 0.18));
        g.fillOval(x0 - 9, y0 - 9, 18, 18);
        g.setFill(Color.web("#0F172A"));
        g.fillOval(x0 - 5, y0 - 5, 10, 10);
        g.setStroke(REF_BLUE);
        g.setLineWidth(2);
        g.strokeOval(x0 - 5, y0 - 5, 10, 10);

        // Arrivée (ambre)
        double[] pf = pointsReference.get(pointsReference.size() - 1);
        double xf = sx(pf[0]);
        double yf = sy(pf[1]);
        g.setFill(Color.rgb(245, 158, 11, 0.16));
        g.fillOval(xf - 11, yf - 11, 22, 22);
        g.setFill(END_AMBER);
        g.fillOval(xf - 5, yf - 5, 10, 10);
        g.setStroke(Color.rgb(15, 23, 42, 0.9));
        g.setLineWidth(1.5);
        g.strokeOval(xf - 5, yf - 5, 10, 10);
    }

    private void dessinerSelection(GraphicsContext g) {
        if (!(trajectoire instanceof TrajectoireComposee composee) || morceauSelectionne < 0) return;
        List<Trajectoire> morceaux = composee.getMorceaux();
        if (morceauSelectionne >= morceaux.size()) return;

        Trajectoire morceau = morceaux.get(morceauSelectionne);
        double longueur = morceau.longueur();
        int n = Math.min(600, Math.max(2, (int) Math.ceil(longueur / 0.5)));

        List<double[]> points = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) {
            PointTrajectoire p = morceau.point(longueur * i / n);
            points.add(new double[]{p.x(), p.y()});
        }

        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        g.setStroke(Color.rgb(245, 158, 11, 0.20));
        g.setLineWidth(9);
        tracerPolyligne(g, points);
        g.setStroke(END_AMBER);
        g.setLineWidth(2.6);
        tracerPolyligne(g, points);
    }

    private void tracerPolyligne(GraphicsContext g, List<double[]> points) {
        g.beginPath();
        boolean premier = true;
        for (double[] p : points) {
            double px = sx(p[0]);
            double py = sy(p[1]);
            if (premier) {
                g.moveTo(px, py);
                premier = false;
            } else {
                g.lineTo(px, py);
            }
        }
        g.stroke();
    }

    private void dessinerTrace(GraphicsContext g) {
        if (resultat == null) return;
        List<Echantillon> ech = resultat.getEchantillons();
        if (ech.size() < 2) return;

        int n = ech.size();
        int pas = Math.max(1, n / 3000);

        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);

        g.setStroke(Color.rgb(16, 185, 129, 0.14));
        g.setLineWidth(5);
        g.setLineDashes(0);
        tracerTrace(g, ech, pas);

        g.setStroke(TRACE_GREEN);
        g.setLineWidth(1.8);
        g.setLineDashes(7, 5);
        tracerTrace(g, ech, pas);
        g.setLineDashes(0);
    }

    private void tracerTrace(GraphicsContext g, List<Echantillon> ech, int pas) {
        g.beginPath();
        boolean premier = true;
        for (int i = 0; i < ech.size(); i += pas) {
            Echantillon e = ech.get(i);
            double px = sx(e.x());
            double py = sy(e.y());
            if (premier) {
                g.moveTo(px, py);
                premier = false;
            } else {
                g.lineTo(px, py);
            }
        }
        Echantillon dernier = ech.get(ech.size() - 1);
        g.lineTo(sx(dernier.x()), sy(dernier.y()));
        g.stroke();
    }

    private void dessinerVehicule(GraphicsContext g, EtatVehicule e, ParametresVehicule p) {
        double L = p.getEmpattement();
        double carrosserieL = L * 1.45;
        double carrosserieW = L * 0.58;
        double centreX = L / 2.0;

        double px = sx(e.getX());
        double py = sy(e.getY());

        g.save();
        Affine t = new Affine();
        t.appendTranslation(px, py);
        t.appendScale(curScale, -curScale);
        t.appendRotation(Math.toDegrees(e.getTheta()), 0, 0);
        g.setTransform(t);

        // Ombre
        g.setFill(Color.rgb(0, 0, 0, 0.35));
        g.fillOval(centreX - carrosserieL * 0.52, -carrosserieW * 0.62,
                carrosserieL * 1.04, carrosserieW * 1.24);

        // Carrosserie
        g.setFill(Color.rgb(30, 41, 59, 0.97));
        g.setStroke(Color.web("#CBD5E1"));
        g.setLineWidth(1.6 / curScale);
        g.fillRoundRect(centreX - carrosserieL / 2.0, -carrosserieW / 2.0,
                carrosserieL, carrosserieW, 0.35, 0.35);
        g.strokeRoundRect(centreX - carrosserieL / 2.0, -carrosserieW / 2.0,
                carrosserieL, carrosserieW, 0.35, 0.35);

        // Pare-brise
        g.setStroke(Color.rgb(56, 189, 248, 0.85));
        g.setLineWidth(1.4 / curScale);
        g.strokeLine(centreX + carrosserieL * 0.10, -carrosserieW * 0.34,
                centreX + carrosserieL * 0.10, carrosserieW * 0.34);

        // Essieux
        g.setStroke(Color.rgb(148, 163, 184, 0.55));
        g.setLineWidth(1.1 / curScale);
        g.strokeLine(0, -carrosserieW * 0.42, 0, carrosserieW * 0.42);
        g.strokeLine(L, -carrosserieW * 0.42, L, carrosserieW * 0.42);

        // Roues
        dessinerRoue(g, 0, -carrosserieW * 0.36, 0, L);
        dessinerRoue(g, 0, carrosserieW * 0.36, 0, L);
        dessinerRoue(g, L, -carrosserieW * 0.36, e.getDelta(), L);
        dessinerRoue(g, L, carrosserieW * 0.36, e.getDelta(), L);

        g.restore();

        // Cap (constante à l'écran)
        double longueurCap = Math.max(18, Math.min(60, L * 0.9 * curScale));
        double capX = px + Math.cos(e.getTheta()) * longueurCap;
        double capY = py - Math.sin(e.getTheta()) * longueurCap;
        g.setStroke(Color.rgb(16, 185, 129, 0.85));
        g.setLineWidth(1.6);
        g.setLineDashes(4, 4);
        g.strokeLine(px, py, capX, capY);
        g.setLineDashes(0);

        // Point P (vert) — marqueur constant
        g.setFill(Color.rgb(16, 185, 129, 0.20));
        g.fillOval(px - 10, py - 10, 20, 20);
        g.setFill(TRACE_GREEN);
        g.fillOval(px - 4.5, py - 4.5, 9, 9);
        g.setStroke(Color.web("#052E24"));
        g.setLineWidth(1.2);
        g.strokeOval(px - 4.5, py - 4.5, 9, 9);
    }

    private void dessinerRoue(GraphicsContext g, double x, double y, double angle, double L) {
        double rw = L * 0.30;
        double rh = L * 0.09;
        g.save();
        Affine a = new Affine();
        a.appendTranslation(x, y);
        a.appendRotation(Math.toDegrees(angle), 0, 0);
        g.transform(a);
        g.setFill(Color.web("#0F172A"));
        g.setStroke(Color.web("#94A3B8"));
        g.setLineWidth(1.1 / curScale);
        g.fillRoundRect(-rw / 2.0, -rh / 2.0, rw, rh, rh, rh);
        g.strokeRoundRect(-rw / 2.0, -rh / 2.0, rw, rh, rh, rh);
        g.restore();
    }

    private void dessinerHud(GraphicsContext g, double w, double h) {
        // Rose des vents
        double nx = w - 34;
        double ny = 34;
        g.setFill(Color.rgb(226, 232, 240, 0.85));
        g.fillPolygon(new double[]{nx, nx + 5, nx}, new double[]{ny - 9, ny + 7, ny + 3}, 3);
        g.setFill(Color.rgb(148, 163, 184, 0.9));
        g.fillPolygon(new double[]{nx, nx - 5, nx}, new double[]{ny - 9, ny + 7, ny + 3}, 3);
        g.setFill(TEXT);
        g.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        g.fillText("N", nx - 3, ny - 14);

        // Zoom
        g.setFill(TEXT_MUTED);
        g.setFont(Font.font("Consolas", 9.5));
        g.fillText(String.format("×%.2f", zoom), w - 58, ny + 22);

        // Échelle
        double[] candidats = {1, 2, 5, 10, 20, 50, 100, 200, 500, 1000, 2000};
        double longueur = candidats[0];
        for (double c : candidats) {
            if (c * curScale <= 140) longueur = c;
        }
        double px = longueur * curScale;
        double bx = w - 24 - px;
        double by = h - 26;
        g.setStroke(Color.rgb(203, 213, 225, 0.75));
        g.setLineWidth(1.4);
        g.strokeLine(bx, by, bx + px, by);
        g.strokeLine(bx, by - 4, bx, by + 4);
        g.strokeLine(bx + px, by - 4, bx + px, by + 4);
        String texte = formatLongueur(longueur);
        g.setFill(TEXT);
        g.setFont(Font.font("Consolas", 9.5));
        g.fillText(texte, bx + px / 2.0 - texte.length() * 2.6, by - 8);

        // Coordonnées souris / repère
        g.setFont(Font.font("Consolas", 10));
        if (sourisDansCarte) {
            double wx = mondeX(sourisX);
            double wy = mondeY(sourisY);
            g.setFill(TEXT);
            g.fillText(String.format("X %8.2f m   Y %8.2f m", wx, wy), 16, h - 14);
        } else {
            g.setFill(TEXT_MUTED);
            g.fillText("REPÈRE LOCAL · MÈTRES", 16, h - 14);
        }

        // Légende
        g.setFont(Font.font("Segoe UI", 9.5));
        double lx = 16;
        double ly = 18;
        g.setStroke(REF_BLUE);
        g.setLineWidth(2);
        g.strokeLine(lx, ly, lx + 18, ly);
        g.setFill(TEXT_MUTED);
        g.fillText("Référence", lx + 24, ly + 3);
        g.setStroke(TRACE_GREEN);
        g.setLineDashes(4, 3);
        g.strokeLine(lx + 88, ly, lx + 106, ly);
        g.setLineDashes(0);
        g.fillText("Trace réelle", lx + 112, ly + 3);
    }

    private void dessinerEtatVide(GraphicsContext g, double w, double h) {
        g.setFill(TEXT_MUTED);
        g.setFont(Font.font("Segoe UI", 12));
        String msg = "Aucune trajectoire — chargez la démo ou ajoutez un morceau";
        g.fillText(msg, w / 2.0 - msg.length() * 3.2, h / 2.0);
    }

    // ------------------------------------------------------------------
    // Cache et géométrie
    // ------------------------------------------------------------------

    private void majCache() {
        if (trajectoire == null) {
            pointsReference = List.of();
            bounds = new Bounds(-10, -10, 10, 10);
            return;
        }
        double longueur = trajectoire.longueur();
        int version = trajectoire instanceof TrajectoireComposee composee ? composee.getVersion() : 0;
        if (trajectoire == cacheTrajectoire
                && version == cacheVersion
                && Double.compare(longueur, cacheLongueur) == 0) {
            return;
        }

        cacheTrajectoire = trajectoire;
        cacheVersion = version;
        cacheLongueur = longueur;

        int n = longueur <= 0 ? 0 : Math.min(6000, Math.max(160, (int) Math.ceil(longueur / 0.25)));
        List<double[]> points = new ArrayList<>(n + 1);
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;

        for (int i = 0; i <= n; i++) {
            PointTrajectoire p = trajectoire.point(longueur * i / Math.max(1, n));
            points.add(new double[]{p.x(), p.y()});
            minX = Math.min(minX, p.x());
            minY = Math.min(minY, p.y());
            maxX = Math.max(maxX, p.x());
            maxY = Math.max(maxY, p.y());
        }

        if (!Double.isFinite(minX)) {
            minX = -10; maxX = 10; minY = -10; maxY = 10;
        }
        if (Math.abs(maxX - minX) < 1e-6) { minX -= 5; maxX += 5; }
        if (Math.abs(maxY - minY) < 1e-6) { minY -= 5; maxY += 5; }

        double marge = Math.max(maxX - minX, maxY - minY) * 0.10 + 3.0;
        pointsReference = points;
        bounds = new Bounds(minX - marge, minY - marge, maxX + marge, maxY + marge);
    }

    private double echelleDeBase(double w, double h) {
        double sx = (w - 2 * PADDING) / Math.max(1e-6, bounds.largeur());
        double sy = (h - 2 * PADDING) / Math.max(1e-6, bounds.hauteur());
        return Math.min(sx, sy);
    }

    private double sx(double x) {
        return getWidth() / 2.0 + panX + (x - curMidX) * curScale;
    }

    private double sy(double y) {
        return getHeight() / 2.0 + panY - (y - curMidY) * curScale;
    }

    private double mondeX(double px) {
        return curMidX + (px - (getWidth() / 2.0 + panX)) / curScale;
    }

    private double mondeY(double py) {
        return curMidY - (py - (getHeight() / 2.0 + panY)) / curScale;
    }

    private static double pasJoli(double cible) {
        double[] candidats = {0.01, 0.02, 0.05, 0.1, 0.2, 0.5, 1, 2, 5, 10, 20, 50,
                100, 200, 500, 1000, 2000, 5000};
        for (double c : candidats) {
            if (c >= cible) return c;
        }
        return 5000;
    }

    private static String formatCoord(double v, double pas) {
        if (Math.abs(v) < 1e-9) v = 0;
        if (pas >= 1) return String.format("%.0f", v);
        if (pas >= 0.1) return String.format("%.1f", v);
        return String.format("%.2f", v);
    }

    private static String formatLongueur(double l) {
        if (l >= 1000) return String.format("%.1f km", l / 1000.0).replace(".0 km", " km");
        return String.format("%.0f m", l);
    }

    private record Bounds(double minX, double minY, double maxX, double maxY) {
        double largeur() { return maxX - minX; }
        double hauteur() { return maxY - minY; }
        double milieuX() { return (minX + maxX) / 2.0; }
        double milieuY() { return (minY + maxY) / 2.0; }
    }
}
