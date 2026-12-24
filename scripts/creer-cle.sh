#!/bin/bash
# Crée la clé de publication de PatternCast et le fichier que Gradle lit pour signer l'app.
# À lancer une seule fois. Rien n'est écrit dans le dépôt : tout va dans ~/.patterncast.
set -euo pipefail
DOSSIER="${PATTERNCAST_SIGNATURE:-$HOME/.patterncast}"
CLE="$DOSSIER/patterncast.jks"
REGLAGES="$DOSSIER/signature.properties"

if [ -e "$CLE" ] || [ -e "$REGLAGES" ]; then
  echo "Une clé existe déjà dans $DOSSIER : rien n'a été modifié."
  exit 1
fi

echo "Choisis un mot de passe (6 caractères minimum, sans accent) et garde-le dans ton gestionnaire de mots de passe."
printf 'Mot de passe : '; IFS= read -rs MDP; echo
printf 'Encore une fois : '; IFS= read -rs MDP2; echo
[ "$MDP" = "$MDP2" ] || { echo "Les deux mots de passe sont différents."; exit 1; }
[ "${#MDP}" -ge 6 ] || { echo "Mot de passe trop court."; exit 1; }

if printf '%s' "$MDP" | LC_ALL=C grep -q '[^ -~]'; then
  echo "Pas d'accent ni de caractère spécial hors clavier anglais : Java les refuse."
  exit 1
fi

umask 077
mkdir -p "$DOSSIER"
MDP="$MDP" keytool -genkeypair -keystore "$CLE" -storetype PKCS12 -alias patterncast \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=PatternCast" -storepass:env MDP
{
  echo "storeFile=$CLE"
  echo "keyAlias=patterncast"
  ECRIT="${MDP//\\/\\\\}"
  case "$ECRIT" in ' '*) ECRIT="\\$ECRIT" ;; esac  # sinon Gradle ignore l'espace du début
  printf 'password=%s\n' "$ECRIT"
} > "$REGLAGES"

echo
echo "Clé créée : $CLE"
echo "Copie le dossier $DOSSIER en lieu sûr, hors de ce Mac."
echo "Sans cette clé, plus aucune mise à jour ne pourra s'installer chez tes utilisateurs."
