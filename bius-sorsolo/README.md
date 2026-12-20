# Bius sorsoló

Nyereményjáték-sorsoló a Bius kézműves oldalhoz, nyerőgép-stílusú pörgéssel.

## Letöltés

A legfrissebb APK: **Releases → Bius-Sorsolo.apk**
Közvetlen link: https://github.com/MrGyozo/sprite-3d/releases/latest/download/Bius-Sorsolo.apk

Telepítéskor egyszer engedélyezni kell az „ismeretlen forrásból” való telepítést.
Az új verzió a régire települ, a mentett lista és a napló megmarad.

## Tudnivalók

- Internet nélkül működik, semmit nem küld sehova.
- A nyertest a kriptográfiai véletlenszám-generátor (crypto.getRandomValues) választja, egyenlő eséllyel.
- Képernyőképről olvasás: a telefonon futó Google ML Kit szövegfelismerés.

## Felépítés

- `android/app/src/main/assets/index.html` – maga a sorsoló (HTML + JavaScript)
- `android/app/src/main/java/.../MainActivity.java` – az Android keret (WebView, képolvasás, vágólap)
- `.github/workflows/bius-sorsolo-apk.yml` – a GitHub minden módosítás után lefordítja az APK-t
