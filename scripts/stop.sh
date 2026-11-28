#!/usr/bin/env bash

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PID_DIR="$ROOT/.pids"

stop() {
  local name="$1"
  local pidfile="$PID_DIR/$2.pid"
  if [ -f "$pidfile" ]; then
    local pid
    pid=$(cat "$pidfile")
    if kill -0 "$pid" 2>/dev/null; then
      kill "$pid" && echo "Stopped $name (pid $pid)"
    else
      echo "$name not running"
    fi
    rm -f "$pidfile"
  else
    echo "$name not running"
  fi
}

stop "Backend"  api
stop "Frontend" web
