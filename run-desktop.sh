#!/bin/bash
# Avvia l'app desktop (Compose Desktop).
#   ./run-desktop.sh                 avvia la finestra
#   ./run-desktop.sh --png out.png   disegna un fotogramma su file, senza finestra
# Il catalogo viene letto da core/data/src/main/assets/catalog (o da $DISCOGRAPHY_CATALOG).
cd "$(dirname "$0")" || exit 1
if [ $# -gt 0 ]; then
  exec ./gradlew :desktopApp:run -q --args="$*"
else
  exec ./gradlew :desktopApp:run -q
fi
