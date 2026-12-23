package com.codevision.smartrecruit.dto;

/** Réponse de connexion / inscription : le jeton JWT et le profil de l'utilisateur. */
public record AuthResponse(String token, UtilisateurResponse utilisateur) {
}
