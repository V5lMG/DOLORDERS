/*
 * Pas de copyright ni de droit d'auteur           04/12/2025
 * EndpointsDolibarr.java
 */
package fr.dolorders.modele.reseau;


/**
 * Fabrique les endpoints Dolibarr (chemins + querystring).
 * Évite les chaînes dispersées dans le code.
 */
public final class EndpointsDolibarr {

    private EndpointsDolibarr() { }

    public static String connexion(String identifiant, String motDePasse) {
        return "login?login=" + identifiant + "&password=" + motDePasse;
    }

    public static String utilisateurParLogin(String identifiant) {
        return "users?sqlfilters=(t.login:=:'" + identifiant + "')";
    }

    public static String telechargementLogoEntreprise(String logoName) {
        return "documents/download?modulepart=mycompany&original_file=logos/" + logoName;
    }
}
