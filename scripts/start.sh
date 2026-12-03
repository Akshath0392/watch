#!/usr/bin/env bash
set -e

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
API_DIR="$ROOT/watch-api"
WEB_DIR="$ROOT/watch-web"
PID_DIR="$ROOT/.pids"

# ── Defaults ───────────────────────────────────────────────
BUILD=false
REBUILD=false
SKIP_TESTS=true   # default: skip tests (faster startup)

# ── Usage ──────────────────────────────────────────────────
usage() {
  cat <<EOF
Usage: $(basename "$0") [options]

Options:
  -b, --build        Compile before starting (mvn package, skip tests by default)
  -r, --rebuild      Clean + compile before starting
  -t, --tests        Run tests during build (requires -b or -r)
  -h, --help         Show this help

Examples:
  ./scripts/start.sh                   # start without building
  ./scripts/start.sh -b                # build then start (tests skipped)
  ./scripts/start.sh -b -t             # build with tests then start
  ./scripts/start.sh -r                # clean-build then start (tests skipped)
  ./scripts/start.sh -r -t             # clean-build with tests then start
EOF
  exit 0
}

# ── Parse args ─────────────────────────────────────────────
while [[ $# -gt 0 ]]; do
  case "$1" in
    -b|--build)   BUILD=true;   shift ;;
    -r|--rebuild) REBUILD=true; shift ;;
    -t|--tests)   SKIP_TESTS=false; shift ;;
    -h|--help)    usage ;;
    *) echo "Unknown option: $1"; usage ;;
  esac
done

mkdir -p "$ROOT/logs" "$PID_DIR"

# ── Build ──────────────────────────────────────────────────
if $REBUILD || $BUILD; then
  cd "$API_DIR"

  MAVEN_ARGS="package"
  if $REBUILD; then
    MAVEN_ARGS="clean $MAVEN_ARGS"
    echo "Clean-rebuilding backend…"
  else
    echo "Building backend…"
  fi

  if $SKIP_TESTS; then
    MAVEN_ARGS="$MAVEN_ARGS -DskipTests"
    echo "  (tests skipped — pass -t to include)"
  else
    echo "  (running tests)"
  fi

  mvn $MAVEN_ARGS
  echo "  Build complete."
  echo ""
fi

# ── Kill helper ────────────────────────────────────────────
# Kills by saved PID (the mvn/npm wrapper) AND by port (the spawned JVM/node child).
kill_service() {
  local pidfile="$1" port="$2" label="$3"

  # Kill saved wrapper PID
  if [ -f "$pidfile" ]; then
    local pid
    pid=$(cat "$pidfile")
    if kill -0 "$pid" 2>/dev/null; then
      echo "Stopping $label wrapper (pid $pid)…"
      kill "$pid" 2>/dev/null || true
    fi
    rm -f "$pidfile"
  fi

  # Kill whatever process is actually holding the port (e.g. the JVM child)
  local port_pids
  port_pids=$(lsof -ti :"$port" 2>/dev/null || true)
  if [ -n "$port_pids" ]; then
    echo "Killing $label on port $port (pid $port_pids)…"
    echo "$port_pids" | xargs kill 2>/dev/null || true
  fi

  # Wait up to 5 s for the port to be free
  local i=0
  while lsof -ti :"$port" >/dev/null 2>&1 && [ $i -lt 10 ]; do
    sleep 0.5; i=$((i+1))
  done
  # Force if still alive
  port_pids=$(lsof -ti :"$port" 2>/dev/null || true)
  [ -n "$port_pids" ] && echo "$port_pids" | xargs kill -9 2>/dev/null || true
}

# ── Backend ────────────────────────────────────────────────
kill_service "$PID_DIR/api.pid" 8080 "backend"
echo "Starting backend…"
cd "$API_DIR"
nohup mvn spring-boot:run > "$ROOT/logs/api.log" 2>&1 &
echo $! > "$PID_DIR/api.pid"
echo "  pid $!  →  logs/api.log"

# ── Frontend ───────────────────────────────────────────────
kill_service "$PID_DIR/web.pid" 5173 "frontend"
echo "Starting frontend…"
cd "$WEB_DIR"
nohup npm run dev > "$ROOT/logs/web.log" 2>&1 &
echo $! > "$PID_DIR/web.pid"
echo "  pid $!  →  logs/web.log"

echo ""
echo "Backend  → http://localhost:8080"
echo "Frontend → http://localhost:5173"
