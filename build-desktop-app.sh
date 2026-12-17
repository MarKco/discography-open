#!/bin/bash
# Genera il bundle macOS dell'app desktop: desktopApp/build/compose/binaries/main/app/Discography.app
#   ./build-desktop-app.sh              costruisce il bundle
#   ./build-desktop-app.sh --open       lo costruisce e lo avvia
# Serve un JDK 22 con i jmods (Corretto 22 va bene): si usa $DISCOGRAPHY_PACKAGING_JDK, altrimenti il JDK 22 trovato da java_home.
# Per costruirlo E installarlo in /Applications: ./build-and-install-desktop-app.sh
# Il catalogo NON è nel pacchetto: l'app lo legge da ~/.discography/catalog (nel tuo caso un link al catalogo del repo).
# Il token Discogs è compilato dentro: il pacchetto è solo per te, non va condiviso.
cd "$(dirname "$0")" || exit 1

JDK="${DISCOGRAPHY_PACKAGING_JDK:-$(/usr/libexec/java_home -v 22 2>/dev/null)}"
if [ -z "$JDK" ] || [ ! -d "$JDK/jmods" ]; then
  echo "Serve un JDK 22 con la cartella jmods (es. Amazon Corretto 22)." >&2
  echo "Impostalo con: DISCOGRAPHY_PACKAGING_JDK=/percorso/del/jdk $0" >&2
  exit 1
fi

DISCOGRAPHY_PACKAGING_JDK="$JDK" ./gradlew :desktopApp:createDistributable -q || exit 1

APP="$PWD/desktopApp/build/compose/binaries/main/app/Discography.app"
[ -d "$APP" ] || { echo "Bundle non trovato: $APP" >&2; exit 1; }
# Il pacchetto è firmato ad hoc con il "hardened runtime": senza l'entitlement audio-input macOS rifiuta il microfono senza nemmeno chiedere
# (l'app non compare tra quelle del Microfono nelle Impostazioni). Si firma di nuovo con desktopApp/entitlements.plist.
codesign --force --deep --options runtime --entitlements desktopApp/entitlements.plist --sign - "$APP" || exit 1
codesign -d --entitlements - "$APP" 2>&1 | grep -q "device.audio-input" || { echo "Entitlement audio-input assente dopo la firma." >&2; exit 1; }
VERSION=$(grep '^appVersionName=' gradle.properties | cut -d= -f2)
echo "Fatto: Discography $VERSION"
echo "  $APP"

[ -e "$HOME/.discography/catalog" ] || echo "Attenzione: manca ~/.discography/catalog (il catalogo non è nel pacchetto: copialo o fai un link)."

case "$1" in
  --open)
    open "$APP"
    ;;
esac
