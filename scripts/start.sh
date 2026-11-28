#!/usr/bin/env bash
set -e

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
API_DIR="$ROOT/watch-api"
WEB_DIR="$ROOT/watch-web"
PID_DIR="$ROOT/.pids"

mkdir -p "$ROOT/logs" "$PID_DIR"

# ── Backend ────────────────────────────────────────────────
if [ -f "$PID_DIR/api.pid" ] && kill -0 "$(cat "$PID_DIR/api.pid")" 2>/dev/null; then
  echo "API already running (pid $(cat "$PID_DIR/api.pid"))"
else
  echo "Starting backend…"
  cd "$API_DIR"
  nohup ./mvnw spring-boot:run > "$ROOT/logs/api.log" 2>&1 &
  echo $! > "$PID_DIR/api.pid"
  echo "  pid $!  →  logs/api.log"
fi

# ── Frontend ───────────────────────────────────────────────
if [ -f "$PID_DIR/web.pid" ] && kill -0 "$(cat "$PID_DIR/web.pid")" 2>/dev/null; then
  echo "Web already running (pid $(cat "$PID_DIR/web.pid"))"
else
  echo "Starting frontend…"
  cd "$WEB_DIR"
  nohup npm run dev > "$ROOT/logs/web.log" 2>&1 &
  echo $! > "$PID_DIR/web.pid"
  echo "  pid $!  →  logs/web.log"
fi

echo ""
echo "Backend  → http://localhost:8080"
echo "Frontend → http://localhost:5173"
