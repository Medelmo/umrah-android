# Umrah-Begleiter

Private Android-App der Familie (Kotlin, Compose). Läuft vollständig auf dem Handy, ohne Internet-Berechtigung.

- `core/`: reine Logik ohne Android (Tresor, Verschlüsselung, Reservepaket, Suche, Sperre) mit Tests.
- `app/`: Oberfläche. Ein Design ist ein Eintrag in `DesignId` (`ui/Design.kt`), es ändert nie Daten oder Bedienung.
- `art/guide3d/`: Blender-Skripte (Python, `bpy`) für die Bilder des Umrah-Leitfadens. Bilder und Wege in `ScenePaths.kt` gehören zusammen.

Ein gezeigtes Dokument lässt sich 1 Minute lang ohne erneutes Entsperren schließen (`core/LockGate.kt`), danach fragt die App wieder.
Ausweis-, Visum- und Policennummern sowie alles zur Gesundheit sind verdeckt, bis man auf das Auge tippt (`core/Secrets.kt`). Freigegebene Notfallkarten bleiben auch gesperrt lesbar.

Der Umrah-Leitfaden (`core/Guide.kt`) ist auch ohne Entsperren offen, damit der Rundenzähler beim Tawaf erreichbar bleibt.

Dieses Repository ist öffentlich, auch die Protokolle und Ergebnisse der Bauläufe.

**Nie ins Repository:** echte Dokumente, Buchungsnummern, Namen, Schlüssel. Beispiele heißen „Muster“, „Papa“, „Kind 1“.

## Sicherheit

Jede Datei ist mit AES-256-GCM verschlüsselt und an ihre id gebunden. Der Tresorschlüssel liegt nur verpackt auf dem Handy, der
Schlüssel dafür im Android Keystore. Er ist nicht an die Displaysperre gebunden, damit eine neue PIN keine Dokumente kostet; das
Entsperren prüft `BiometricPrompt` getrennt. Google-Backup ist aus. Umzug und Reserve laufen über das Reservepaket (PBKDF2, Passwort).

## Bauen

`./gradlew :core:test :app:assembleDebug`. Die Testfassung heißt `de.elmouddene.umrah.test` und ist nur für Musterdaten gedacht.
Die echte Fassung braucht den Release-Schlüssel (`signing/keystore.properties` oder GitHub-Secrets) und kommt über den ElMouddene-AppStore.

## Veröffentlichung

Jeder Push auf `main` durchläuft erst alle Tests. Enthält er `feat:` oder `fix:`, entsteht eine neue Version mit signierter APK am
GitHub-Release, die der Familien-AppStore übernimmt. Das Zertifikat ist in `config/release-cert.sha256` festgelegt, eine andere Signatur
bricht den Ablauf ab. Schlüssel und Passwort liegen nie im Repository.
