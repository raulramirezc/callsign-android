#!/usr/bin/env bash
set -euo pipefail

# Ubicarse siempre en la carpeta donde se extrajo el ZIP
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

REPO_NAME="${1:-callsign-android}"
VISIBILITY="${2:---private}"
OUT_DIR="/sdcard/Download/Callsign"

echo "==> [1/6] Verificando herramientas (git, gh)..."
MISSING=()
command -v git >/dev/null 2>&1 || MISSING+=("git")
command -v gh >/dev/null 2>&1 || MISSING+=("gh")
if [ "${#MISSING[@]}" -gt 0 ]; then
    if command -v pkg >/dev/null 2>&1; then
        pkg update -y && pkg install -y "${MISSING[@]}"
    else
        echo "Error: instala manualmente: ${MISSING[*]}"
        exit 1
    fi
fi

echo "==> [2/6] Verificando sesión en GitHub CLI..."
if ! gh auth status >/dev/null 2>&1; then
    echo "Inicia sesión en GitHub (HTTPS -> Web browser):"
    gh auth login
fi

GH_USER="$(gh api user -q .login)"
echo "    Usuario autenticado: $GH_USER"

# Configurar git user.name / user.email si no existen para evitar errores al hacer commit
if ! git config --get user.name >/dev/null 2>&1; then
    git config user.name "$GH_USER"
fi
if ! git config --get user.email >/dev/null 2>&1; then
    git config user.email "${GH_USER}@users.noreply.github.com"
fi

echo "==> [3/6] Preparando repositorio Git local..."
if [ ! -d ".git" ]; then
    git init -b main
fi
git add .
if ! git diff --cached --quiet; then
    git commit -m "feat: Callsign Android v1.0 (Z Fold + S24 Ultra OLED)"
else
    echo "    Sin cambios nuevos para commit."
fi

echo "==> [4/6] Subiendo a GitHub ($GH_USER/$REPO_NAME)..."
if gh repo view "${GH_USER}/${REPO_NAME}" >/dev/null 2>&1; then
    git remote remove origin 2>/dev/null || true
    git remote add origin "https://github.com/${GH_USER}/${REPO_NAME}.git"
    git push -u origin main --force
else
    gh repo create "$REPO_NAME" "$VISIBILITY" --source=. --remote=origin --push
fi

echo "==> [5/6] Esperando compilación en GitHub Actions..."
sleep 6
RUN_ID=""
for i in $(seq 1 12); do
    RUN_ID="$(gh run list --repo "${GH_USER}/${REPO_NAME}" --branch main -L 1 --json databaseId -q '.[0].databaseId' 2>/dev/null || true)"
    if [ -n "$RUN_ID" ]; then
        break
    fi
    sleep 3
done

if [ -z "$RUN_ID" ]; then
    echo "No se detectó el workflow automáticamente. Revisa en: https://github.com/${GH_USER}/${REPO_NAME}/actions"
    exit 1
fi

echo "    Siguiendo ejecución #$RUN_ID..."
gh run watch "$RUN_ID" --repo "${GH_USER}/${REPO_NAME}" --exit-status

echo "==> [6/6] Descargando APK compilado..."
mkdir -p "$OUT_DIR"
rm -f "$OUT_DIR/app-debug.apk"
gh run download "$RUN_ID" --repo "${GH_USER}/${REPO_NAME}" -n callsign-debug-apk -D "$OUT_DIR"

APK_PATH="$OUT_DIR/app-debug.apk"
echo ""
echo "=========================================="
echo " APK listo en: $APK_PATH"
echo "=========================================="

if command -v termux-open >/dev/null 2>&1; then
    echo "Abriendo instalador..."
    termux-open "$APK_PATH" || true
else
    echo "Abre Mis Archivos -> Descargas -> Callsign -> app-debug.apk para instalar."
fi
