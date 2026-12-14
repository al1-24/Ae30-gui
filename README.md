# AE-30 Réglages — application Android

Interface graphique Android (Kotlin + Jetpack Compose) pour le paramétrage système de base du
Roland Aerophone AE-30, connecté en **MIDI Bluetooth LE** ou **MIDI USB** (USB-OTG).

## Fonctionnalités

- Détection automatique des appareils MIDI BLE et USB via l'API `android.media.midi`
  (les deux transports convergent vers la même couche de connexion).
- Connexion / déconnexion à l'AE-30 depuis un écran « Appareils ».
- Écran « Réglages système » organisé en 4 onglets :
  - **Capteur de souffle** : sensibilité, courbe, seuil de déclenchement.
  - **Touches** : sensibilité, bascule vibraphone.
  - **Jeu** : transposition, décalage d'octave.
  - **MIDI** : canal MIDI, Local Control.
- Lecture de tous les paramètres depuis l'AE-30 (requêtes SysEx `RQ1`) avec bouton
  « Lire depuis l'AE-30 ».
- Écriture instantanée d'un paramètre (message SysEx `DT1` avec checksum Roland) au
  relâchement du curseur, ou via les boutons à choix pour les paramètres enum.
- Gestion des valeurs signées (transposition ±12, octave ±2) en complément à 2 sur 7 bits.

## Avertissement important : adresses SysEx

Le protocole Roland DT1 (`F0 41 dev 00 00 <model> 12 <addr> <data> <checksum> F7`) est utilisé,
avec l'ID de modèle `00 00 27` supposé pour la famille Aerophone. **Les adresses 4 octets du
catalogue (`Ae30Parameters.kt`) sont un point de départ plausibles, non garanties.**

Avant l'usage réel :

1. Récupère la *MIDI Implementation* officielle de l'AE-30 (fournie par Roland avec l'instrument,
   ou section « Support » de la page produit).
2. Vérifie/corrige l'ID de modèle et la table d'adresses de la zone « System » dans
   `app/src/main/java/com/example/ae30settings/settings/Ae30Parameters.kt` (constante
   `SYSTEM_BASE_*` et adresses de chaque `ParameterDef`).
3. Fais d'abord un essai sur un paramètre inoffensif (par ex. le canal MIDI) avant de manipuler
   la sensibilité du souffle.

Un mauvais message SysEx est normalement ignoré par l'instrument, mais la prudence reste de mise.

## Structure du code

```
app/src/main/java/com/example/ae30settings/
├── MainActivity.kt              Navigation en 2 écrans
├── midi/
│   ├── MidiConnectionManager.kt Détection, ouverture, envoi/réception MIDI (BLE + USB)
│   └── RolandSysex.kt           Trames DT1/RQ1, checksum Roland, parse des réponses
├── settings/
│   ├── Ae30Parameters.kt        Catalogue des paramètres (adresses, min/max, choix)
│   └── SettingsRepository.kt    Lecture RQ1/écriture DT1, valeurs signées, erreurs
├── viewmodel/SettingsViewModel.kt  État UI + orchestration
└── ui/                          Écrans Compose (connexion + réglages) et thème
```

## Compilation

Sous Android Studio (Ladybug ou plus récent, JDK 17) : *File > Open* sur ce dossier,
laisser Gradle synchroniser puis *Run*. Ou en ligne de commande :

```bash
./gradlew :app:assembleDebug
```

Configuration : `minSdk 26`, `targetSdk 34`, Kotlin 2.0.20, AGP 8.5.2, Compose BOM 2024.09.03.

## Utilisation

1. Sur Android 12+, accepte les permissions `BLUETOOTH_SCAN` et `BLUETOOTH_CONNECT` à la demande.
2. Pour le BLE : active le Bluetooth du téléphone ; l'AE-30 apparaît dans la liste d'appareils MIDI
   (Android gère lui-même l'association MIDI-BLE via son service système). La première connexion
   peut demander une confirmation d'appairage.
3. Pour l'USB : branche l'AE-30 via un câble/hub USB-OTG, il apparaît immédiatement.
4. Appuie sur « Connecter », puis « Ouvrir les réglages système ».
5. « Lire depuis l'AE-30 » synchronise l'interface avec l'état réel de l'instrument.
