# Block Blast Bot

Application Android native conçue pour analyser et jouer au **véritable jeu Block Blast** affiché sur le téléphone.

> Projet indépendant, non affilié à Hungry Studio. Il ne contient pas de copie du jeu original.

## Objectif

- Capturer l'écran du jeu après autorisation Android.
- Reconnaître le plateau et les trois zones de pièces.
- Calculer des placements légaux.
- Exécuter les glisser-déposer via le service d'accessibilité Android.
- Réanalyser le plateau après chaque coup.
- Proposer Démarrer, Pause et Arrêter.

## Architecture

- **Kotlin / Android** : application et interface.
- **MediaProjection** : capture d'écran après confirmation système.
- **ImageReader** : conversion des images capturées en bitmaps.
- **BoardVisionAnalyzer** : première reconnaissance pixel à partir de rectangles calibrés.
- **MoveSolver** : recherche de placements légaux.
- **GameAutomationEngine** : attend trois images stables, choisit un coup et demande un geste tactile.
- **AccessibilityService** : glisser-déposer après activation explicite par l'utilisateur.

## État du développement

- [x] Application Android native et interface.
- [x] Capture MediaProjection avec notification persistante.
- [x] Transmission des bitmaps capturés à l'analyseur.
- [x] Première reconnaissance de la grille et des pièces par échantillonnage de pixels.
- [x] Échelle des pièces du support et point de départ du glissement adaptés aux blocs plus petits (estimation initiale 47%, à valider sur téléphone).
- [x] Calibration manuelle de quatre rectangles (plateau + trois emplacements de pièces).
- [x] Contrôles Démarrer / Pause / Arrêter.
- [x] Connexion du solveur aux gestes Android.
- [x] Attente de trois images stables et limitation à un geste par état reconnu.
- [ ] Calibration guidée par toucher sur le Galaxy A22 5G.
- [ ] Ajustement de la vision aux thèmes, couleurs et animations de la version Block Blast installée.
- [ ] Validation sur captures réelles et longues parties.
- [x] Tests unitaires et compilation de l'APK debug réussis sur GitHub Actions (commit `ffa10a9`).
- [ ] Installation et validation du comportement sur le Galaxy A22 5G.

**Important :** la chaîne capture → analyse → solveur → geste est maintenant reliée dans le code, mais la reconnaissance pixel reste expérimentale. Les 16 coordonnées doivent être mesurées sur l'écran réel. Ne démarre pas avec des rectangles approximatifs : le bot pourrait faire glisser une pièce au mauvais endroit. La compilation et le comportement sur le téléphone ne sont pas encore confirmés.

## Calibration

Dans l'application, saisir 16 nombres séparés par des virgules, tous compris entre 0 et 1 :

1. Rectangle du plateau : gauche, haut, droite, bas.
2. Zone de la pièce 1 : gauche, haut, droite, bas.
3. Zone de la pièce 2 : gauche, haut, droite, bas.
4. Zone de la pièce 3 : gauche, haut, droite, bas.

Les coordonnées sont normalisées par rapport à la capture complète. Les rectangles doivent entourer précisément le plateau et chaque pièce (son contour complet). Les blocs du support sont estimés à 47% de la taille d'une case du plateau ; cette estimation doit être vérifiée sur le téléphone. Les exemples de coordonnées ne sont pas universels.

## Utilisation prévue

1. Ouvrir Block Blast et démarrer une partie.
2. Ouvrir Block Blast Bot et autoriser la capture d'écran.
3. Activer le service d'accessibilité Android.
4. Saisir et enregistrer les 16 coordonnées mesurées.
5. Revenir au jeu sans arrêter la capture.
6. Appuyer sur **Démarrer le bot**.
7. Utiliser **Pause** ou **Arrêter la capture** à tout moment.

La capture est soumise au consentement Android et les images sont traitées localement.

## Construire

Avec Android SDK 35 et Java 17 :

```bash
gradle testDebugUnitTest
gradle assembleDebug
```
