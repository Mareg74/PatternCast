#!/bin/bash
# Installe PatternCast sur la Thor puis enregistre une capture de chaque écran à chaque appui sur Entrée.
# Résultats dans build/essai-thor/ (dossier non suivi par git). Ne change aucun réglage de la Thor.
set -euo pipefail
cd "$(dirname "$0")/.."
ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
[ -x "$ADB" ] || ADB="$(command -v adb)" || { echo "adb introuvable."; exit 1; }

SERIE=""
for s in $("$ADB" devices | awk '$2 == "device" {print $1}'); do
  modele="$("$ADB" -s "$s" shell getprop ro.product.model </dev/null | tr -d '\r')"
  echo "Appareil : $modele"
  case "$modele" in *[Tt][Hh][Oo][Rr]*) SERIE="$s" ;; esac
done
[ -n "$SERIE" ] || { echo "Thor introuvable dans « adb devices »."; exit 1; }
thor() { "$ADB" -s "$SERIE" "$@" </dev/null; }

echo "Compilation…"
[ "${SANS_COMPILER:-}" = 1 ] || ./gradlew :app:assembleDebug
echo "Installation (les réglages de l'app sont conservés)…"
thor install -r app/build/outputs/apk/debug/app-debug.apk

SORTIE="build/essai-thor/$(date +%Y%m%d-%H%M%S)"
mkdir -p "$SORTIE"
thor shell am start -n com.patterncast.app/.MainActivity
sleep 3
thor shell dumpsys display > "$SORTIE/ecrans.txt"
thor shell dumpsys SurfaceFlinger --display-id > "$SORTIE/identifiants.txt"

echo
echo "Règle une mire sur la Thor, écris son nom ici puis Entrée. « fin » pour terminer."
n=0
while printf '> ' && IFS= read -r nom; do
  [ "$nom" = fin ] && break
  n=$((n + 1))
  propre="$(printf '%s' "${nom:-capture}" | tr -c 'A-Za-z0-9\n' '-')"
  thor shell dumpsys SurfaceFlinger --display-id > "$SORTIE/identifiants.txt"
  for id in $(awk '/^Display [0-9]+/ {print $2}' "$SORTIE/identifiants.txt"); do
    fichier="$SORTIE/$(printf '%02d' "$n")-$propre-$id.png"
    thor exec-out screencap -d "$id" -p > "$fichier" || true
    if [ -s "$fichier" ]; then echo "  enregistré : $fichier"; else rm -f "$fichier"; echo "  écran $id : capture impossible"; fi
  done
done

pid="$(thor shell pidof com.patterncast.app | tr -d '\r' || true)"
[ -n "$pid" ] && thor logcat -d --pid="$pid" > "$SORTIE/journal.txt" || echo "L'app n'est plus ouverte : plantage possible." | tee "$SORTIE/journal.txt"
thor logcat -d -b crash > "$SORTIE/plantages.txt" || true
echo "Terminé : $SORTIE"
