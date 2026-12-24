#!/usr/bin/env bash
set -euo pipefail

REPO_RAW="https://raw.githubusercontent.com/alexch91-web/VidaaTorrServ/main/desktop"
MODE="auto"
AUTOSTART="on"
for arg in "$@"; do
  case "$arg" in
    --gui) MODE="gui" ;;
    --cli|--console) MODE="cli" ;;
    --no-autostart) AUTOSTART="off" ;;
  esac
done

if [ "$MODE" = "auto" ]; then
  if [ -n "${DISPLAY:-}" ] || [ -n "${WAYLAND_DISPLAY:-}" ]; then
    MODE="gui"
  else
    MODE="cli"
  fi
fi

SRC_DIR=""
if [ -n "${BASH_SOURCE[0]:-}" ] && [ -f "${BASH_SOURCE[0]}" ]; then
  SRC_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
fi

INSTALL_DIR="$HOME/.local/share/vidaa-dv-server"
BIN_LINK="$HOME/.local/bin/vidaa-dv-server"

echo "=== VidaaTorrServ: Linux Installer ($MODE) ==="

# 1. Auto-install Node.js depending on Linux distro
if ! command -v node >/dev/null 2>&1; then
  echo "Node.js not found Р Р†Р вЂљРІР‚Сњ installing automatically..."
  SUDO=""
  [ "$(id -u)" -ne 0 ] && command -v sudo >/dev/null 2>&1 && SUDO="sudo"
  if command -v apt-get >/dev/null 2>&1; then
    $SUDO apt-get update -y && $SUDO apt-get install -y nodejs curl
  elif command -v dnf >/dev/null 2>&1; then
    $SUDO dnf install -y nodejs curl
  elif command -v pacman >/dev/null 2>&1; then
    $SUDO pacman -Sy --noconfirm nodejs curl
  elif command -v apk >/dev/null 2>&1; then
    $SUDO apk add --no-cache nodejs curl
  elif command -v zypper >/dev/null 2>&1; then
    $SUDO zypper install -y nodejs curl
  else
    echo "Please install Node.js manually and re-run this script."
    exit 1
  fi
fi
NODE_BIN="$(command -v node)"

# 2. Copy local files or download from GitHub
mkdir -p "$INSTALL_DIR" "$HOME/.local/bin"
for f in vidaa-dv-server.js ui.html qr_donate.png logo.png; do
  if [ -n "$SRC_DIR" ] && [ -f "$SRC_DIR/$f" ]; then
    cp -f "$SRC_DIR/$f" "$INSTALL_DIR/$f"
  else
    curl -fsSL "$REPO_RAW/$f" -o "$INSTALL_DIR/$f"
  fi
done
chmod +x "$INSTALL_DIR/vidaa-dv-server.js"

# 3. Create CLI launcher in ~/.local/bin/vidaa-dv-server
cat > "$BIN_LINK" <<EOF
#!/usr/bin/env bash
exec "$NODE_BIN" "$INSTALL_DIR/vidaa-dv-server.js" "\$@"
EOF
chmod +x "$BIN_LINK"
echo "CLI command ready: $BIN_LINK (--cli / --gui)"

# 4. GUI shortcut (.desktop)
if [ "$MODE" = "gui" ]; then
  APP_DIR="$HOME/.local/share/applications"
  mkdir -p "$APP_DIR"
  DESKTOP_FILE="$APP_DIR/vidaa-dv-server.desktop"
  cat > "$DESKTOP_FILE" <<EOF
[Desktop Entry]
Type=Application
Name=VidaaTorrServ
Comment=TorrServer + Dolby Vision Proxy for Hisense VIDAA
Exec=$NODE_BIN $INSTALL_DIR/vidaa-dv-server.js --gui
Icon=$INSTALL_DIR/logo.png
Terminal=false
Categories=AudioVideo;Network;
EOF
  chmod +x "$DESKTOP_FILE"
  if [ -d "$HOME/Desktop" ]; then
    cp -f "$DESKTOP_FILE" "$HOME/Desktop/VidaaTorrServ.desktop"
    chmod +x "$HOME/Desktop/VidaaTorrServ.desktop"
  fi
  echo "Desktop shortcut created (.desktop)"
fi

# 5. Autostart (XDG autostart for GUI, systemd service for Console)
if [ "$AUTOSTART" = "on" ]; then
  "$NODE_BIN" "$INSTALL_DIR/vidaa-dv-server.js" --autostart on "--$MODE"
  if [ "$MODE" = "cli" ]; then
    if [ "$(id -u)" -eq 0 ]; then
      systemctl start vidaa-dv-server.service || true
    else
      systemctl --user start vidaa-dv-server.service || true
      loginctl enable-linger "$USER" 2>/dev/null || true
    fi
    echo "Linux Console autostart (systemd): ON & started"
  else
    echo "Linux GUI autostart (~/.config/autostart): ON"
  fi
fi

echo ""
echo "Done! Р Р†РІвЂћСћРўС’ Support / Р В РЎСџР В РЎвЂўР В РўвЂР В РўвЂР В Р’ВµР РЋР вЂљР В Р’В¶Р В Р’В°Р РЋРІР‚С™Р РЋР Р‰: https://pay.cloudtips.ru/p/3871681d"
if [ "$MODE" = "gui" ]; then
  nohup "$NODE_BIN" "$INSTALL_DIR/vidaa-dv-server.js" --gui >/dev/null 2>&1 &
else
  echo "Manual console view: $BIN_LINK --cli"
fi
