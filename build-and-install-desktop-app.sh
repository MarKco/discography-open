#!/bin/bash
# Costruisce l'app desktop (./build-desktop-app.sh) e la installa in /Applications, al posto della versione precedente.
#   ./build-and-install-desktop-app.sh          costruisce e installa
#   ./build-and-install-desktop-app.sh --open   costruisce, installa e avvia
# Se l'app è aperta viene chiusa con calma (salva posizione e dimensione della finestra) prima di sostituirla.
cd "$(dirname "$0")" || exit 1

./build-desktop-app.sh || exit 1
APP="$PWD/desktopApp/build/compose/binaries/main/app/Discography.app"

if pgrep -x Discography >/dev/null; then
  echo "Chiudo l'app in esecuzione…"
  osascript -e 'tell application "Discography" to quit' >/dev/null 2>&1
  for _ in $(seq 1 20); do pgrep -x Discography >/dev/null || break; sleep 0.5; done
  pgrep -x Discography >/dev/null && { echo "L'app è ancora aperta: chiudila e rilancia lo script." >&2; exit 1; }
fi

rm -rf /Applications/Discography.app && cp -R "$APP" /Applications/ || exit 1
echo "Installata in /Applications/Discography.app"
[ "$1" = "--open" ] && open /Applications/Discography.app
exit 0
