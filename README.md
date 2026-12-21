# Block Blast Bot

Application Android native qui analyse et joue automatiquement au **véritable jeu Block Blast** affiché sur le téléphone.

> Projet indépendant, non affilié à Hungry Studio. Il ne contient pas de copie du jeu original.

## Objectif

- Reconnaître la grille et les pièces depuis l'écran du téléphone.
- Calculer une séquence de placements avec un moteur de recherche.
- Exécuter les glisser-déposer via un service d'accessibilité Android.
- Proposer Démarrer, Pause et Arrêter.
- Demander explicitement les autorisations Android nécessaires.

## Architecture

- **Kotlin / Android** : application et interface.
- **Solver Kotlin** : moteur de décision indépendant de l'interface.
- **MediaProjection (étape suivante)** : capture d'écran avec consentement système.
- **AccessibilityService** : gestes tactiles autorisés par l'utilisateur.
- **Tests unitaires** : validation du moteur sur des grilles synthétiques.

## État du développement

### Première étape
- [x] Structure Android native initiale.
- [x] Interface de contrôle.
- [x] Service d'accessibilité déclaré.
- [x] Premier moteur de placement déterministe.
- [ ] Capture d'écran MediaProjection.
- [ ] Reconnaissance visuelle adaptative de la grille et du plateau de pièces.
- [ ] Calibration des coordonnées et gestes de glisser-déposer.
- [ ] Tests sur le vrai jeu et APK de release.

## Construire

Ouvrir le dossier dans Android Studio avec Android SDK installé, puis lancer :

```bash
./gradlew assembleDebug
```

Le projet cible Android 8.0 (API 26) et versions ultérieures.

## Utilisation prévue

1. Ouvrir Block Blast et démarrer une partie.
2. Ouvrir Block Blast Bot.
3. Accorder les autorisations expliquées dans l'application.
4. Démarrer l'analyse, puis laisser le bot jouer.
5. Utiliser Pause ou Arrêter à tout moment.

La capture d'écran et les gestes ne seront activés qu'après consentement explicite de l'utilisateur. La précision dépendra du thème, de la résolution et de la version du jeu.
