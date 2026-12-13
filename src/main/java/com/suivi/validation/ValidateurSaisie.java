package com.suivi.validation;

/**
 * Validation des saisies numériques du gestionnaire de trajectoire.
 * Les messages sont destinés à être affichés tels quels à l'utilisateur.
 */
public final class ValidateurSaisie {

    private static final double LONGUEUR_MAX = 100_000.0;
    private static final double RAYON_MAX = 1_000_000.0;
    private static final double ANGLE_MAX = 360.0;

    private ValidateurSaisie() {
    }

    public static double longueur(String texte) {
        double valeur = nombre(texte, "longueur");
        if (valeur <= 0) {
            throw new IllegalArgumentException("La longueur doit être strictement positive.");
        }
        if (valeur > LONGUEUR_MAX) {
            throw new IllegalArgumentException("La longueur ne peut pas dépasser 100 000 m.");
        }
        return valeur;
    }

    public static double rayon(String texte) {
        double valeur = nombre(texte, "rayon");
        if (valeur <= 0) {
            throw new IllegalArgumentException("Le rayon doit être strictement positif.");
        }
        if (valeur > RAYON_MAX) {
            throw new IllegalArgumentException("Le rayon ne peut pas dépasser 1 000 000 m.");
        }
        return valeur;
    }

    public static double angleDegres(String texte) {
        double valeur = nombre(texte, "angle");
        if (Math.abs(valeur) < 1e-9) {
            throw new IllegalArgumentException("L'angle doit être différent de 0°.");
        }
        if (Math.abs(valeur) > ANGLE_MAX) {
            throw new IllegalArgumentException("L'angle doit être compris entre -360° et 360°.");
        }
        return valeur;
    }

    private static double nombre(String texte, String champ) {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le champ « " + champ + " » est vide.");
        }
        String normalise = texte.trim().replace(',', '.');
        double valeur;
        try {
            valeur = Double.parseDouble(normalise);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Le champ « " + champ + " » doit être un nombre (exemple : 12.5).");
        }
        if (!Double.isFinite(valeur)) {
            throw new IllegalArgumentException("Le champ « " + champ + " » doit être un nombre fini.");
        }
        return valeur;
    }
}
