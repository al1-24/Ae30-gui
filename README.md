# AE-30 Réglages — application Android

Interface graphique Android (Kotlin + Jetpack Compose) pour le paramétrage système de base du
Roland Aerophone AE-30 (et AE-20, même carte d'adresses), connecté en **MIDI Bluetooth LE** ou
**MIDI USB** (USB-OTG).

## Fonctionnalités

- Détection automatique des appareils MIDI BLE et USB via l'API `android.media.midi`.
- Connexion / déconnexion à l'AE-30 depuis un écran « Appareils ».
- Écran « Réglages système » organisé en 4 onglets :
  - **Souffle & bite** : sensibilité du souffle (Breath Adjust), courbe du souffle (L5…H5),
    mode de contrôle bite, sensibilité bite E-Wind.
  - **Touches & jeu** : mode de doigté, délai des touches, touche d'octave, mode Hold,
    transposition système (−5…+6), Key Shift général (±24).
  - **Son & écran** : contraste de l'écran, volume de sortie (−96…+12 dB).
  - **MIDI** : son interne en mode MIDI, source de transposition, vitesse MIDI, vélocité MIDI OUT.
- Lecture de tous les paramètres depuis l'AE-30 (requêtes SysEx `RQ1`).
- Écriture instantanée d'un paramètre (message SysEx `DT1` avec checksum Roland).
- Bouton **Sauvegarder** : envoie la commande de commit System documentée
  (`DT1` vers `0F 00 10 00`) pour persistre les réglages dans l'instrument
  (sinon les changements restent volatils jusqu'à la sauvegarde).

## Source des adresses SysEx

Les adresses viennent de la **MIDI Implementation officielle Roland**
(*Aerophone Pro AE-30 / Aerophone AE-20 MIDI Implementation*, v2.01, jan. 2022) :

- ID de modèle SysEx : `00 00 00 7D` (4 octets), trames
  `F0 41 <dev> 00 00 00 7D <11|RQ1|12|DT1> <addr 4 octets> <data|size> <checksum> F7`.
- Bloc **System** à `00 00 00 00` ; les paramètres édités ici sont dans la sous-zone
  *System Common* (offsets directs) : contraste `00`, son interne MIDI `05`, mode transposition `06`,
  Key Shift `0C` (offset +64), volume de sortie `0E` (offset +128), vélocité MIDI OUT `22`,
  doigté `39`, délai touches `3A`, touche d'octave `3B`, sensibilité souffle `3D`,
  courbe souffle `3E`, mode bite `41`, sensibilité bite E-Wind `42`, vitesse MIDI `52` (offset +1),
  mode Hold `53`, transposition système `77` (offset +64).
- Les valeurs signées utilisent un **offset sur le fil** (ex. transposition −5…+6 stockée
  `59`…`6A` avec 64 = 0), pas un complément à 2.
- La commande de sauvegarde System (`0F 00 10 00`) est documentée par le projet open-source
  [aerophoneCompanion](https://github.com/wrongwaycorrigan/aerophoneCompanion) (MIT) et a été
  vérifiée sur un vrai AE-30 par le projet
  [ericdano/AerophoneEditor](https://github.com/ericdano/AerophoneEditor) (notes `AE30_SYSEX_NOTES.md`).

Note : l'AE-30 n'expose **pas** de paramètre « canal MIDI » ni « Local Control » au niveau System ;
ces réglages n'apparaissent donc pas dans l'application.

## Structure du code

```
app/src/main/java/com/example/ae30settings/
├── MainActivity.kt              Navigation en 2 écrans
├── midi/
│   ├── MidiConnectionManager.kt Détection, ouverture, envoi/réception MIDI (BLE + USB)
│   └── RolandSysex.kt           Trames DT1/RQ1 (ID modèle 00 00 00 7D), checksum, parse
├── settings/
│   ├── Ae30Parameters.kt        Catalogue des paramètres (adresses vérifiées, offset d'affichage)
│   └── SettingsRepository.kt    Lecture RQ1/écriture DT1, commit System, erreurs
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
   (Android gère lui-même l'association MIDI-BLE via son service système).
3. Pour l'USB : branche l'AE-30 via un câble/hub USB-OTG, il apparaît immédiatement.
4. Appuie sur « Connecter », puis « Ouvre les réglages système ».
5. « Lire depuis l'AE-30 » synchronise l'interface avec l'état réel de l'instrument.
6. Modifie les paramètres (envoi immédiat), puis « Sauvegarder » pour les persistre
   dans l'instrument.
7. Si l'app officielle Roland *Aerophone Pro Editor* est ouverte en même temps, fermez-la :
   deux éditeurs simultanés se disputent le SysEx.
