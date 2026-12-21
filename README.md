# Block Blast Bot

Application Android native conçue pour analyser et jouer automatiquement au **véritable jeu Block Blast** affiché sur le téléphone.

> Projet indépendant, non affilié à Hungry Studio. Il ne contient pas de copie du jeu original.

## Objectif final

- Capturer l'écran du jeu après autorisation Android.
- Reconnaître les 8 × 8 cases (ou la dimension réellement détectée), les pièces disponibles et leur position.
- Calculer une séquence de placements légaux.
- Exécuter les glisser-déposer via le service d'accessibilité Android.
- Continuer à analyser le plateau après chaque coup jusqu'à ce qu'aucun placement ne soit possible.
- Proposer Démarrer, Pause et Arrêter et permettre l'arrêt immédiat.

## Architecture

- **Kotlin / Android** : application et interface.
- **MediaProjection** : capture d'écran après confirmation système, avec notification de premier plan.
- **ImageReader** : réception et libération des images capturées.
- **Vision (à compléter)** : détection des limites du plateau, cellules occupées et trois pièces.
- **Solver Kotlin** : recherche de placements légaux et évaluation de la position.
- **AccessibilityService** : gestes tactiles autorisés explicitement dans les paramètres Android.
- **Tests unitaires** : validation du modèle de plateau et du moteur de décision.

## État du développement

### Base Android et capture
- [x] Structure Android native initiale.
- [x] Interface de contrôle.
- [x] Service d'accessibilité déclaré avec capacité de gestes.
- [x] Premier moteur de placement déterministe.
- [x] Demande de permission MediaProjection par la boîte de dialogue Android.
- [x] Service de capture au premier plan avec notification persistante.
- [x] Réception des images via ImageReader et compteur de frames.
- [x] Arrêt et libération des ressources de capture.
- [ ] Reconnaissance visuelle du plateau et des pièces.
- [ ] Calibration des coordonnées des trois emplacements de pièces et des cases.
- [ ] Orchestration Démarrer / Pause / Reprendre / Arrêter.
- [ ] Exécution séquentielle des gestes avec vérification du résultat après chaque coup.
- [ ] Tests sur le vrai jeu et APK de release signé.


### Première couche de vision (en développement)
- [x] Analyseur Kotlin de pixels pour une grille 8 × 8 et trois zones de pièces.
- [x] Seuils configurables pour repérer les blocs colorés.
- [x] Calibration par rectangles normalisés afin d'éviter de supposer les mêmes coordonnées sur tous les téléphones.
- [ ] Écran de calibration guidée sur le Galaxy A22 5G.
- [ ] Transmission des bitmaps capturés à l'analyseur en temps réel.
- [ ] Validation visuelle sur plusieurs captures réelles du jeu avant d'autoriser les gestes.

L'analyseur ajouté est une première base : il ne doit pas être considéré comme validé sur le jeu réel. Les rectangles d'exemple sont indicatifs et doivent être calibrés sur l'écran du téléphone. Aucun geste automatique n'est déclenché à ce stade.

**Important :** cette étape confirme la réception des images, mais ne joue pas encore automatiquement. La vision et la calibration doivent être ajoutées avant d'autoriser des gestes automatiques.

## Construire

Dans Android Studio, ouvrir le dépôt puis lancer :

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

Le projet cible Android 8.0 (API 26) et versions ultérieures, compile avec Android SDK 35 et Java 17.

## Utilisation de la capture

1. Ouvrir Block Blast et démarrer une partie.
2. Ouvrir Block Blast Bot.
3. Appuyer sur **Autoriser la capture d'écran** et accepter la boîte de dialogue Android.
4. Android affiche une notification tant que la capture fonctionne.
5. Appuyer sur **Arrêter la capture** pour libérer la session.
6. Activer le service d'accessibilité uniquement lorsque les gestes seront nécessaires.

La capture est soumise au consentement Android et ne doit pas être utilisée pour enregistrer ou transmettre l'écran. Les images restent traitées localement dans l'application.
