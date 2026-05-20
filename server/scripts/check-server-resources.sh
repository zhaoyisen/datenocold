#!/usr/bin/env bash
set -euo pipefail

mem_total_mb="$(awk '/MemTotal/ {print int($2 / 1024)}' /proc/meminfo)"
mem_available_mb="$(awk '/MemAvailable/ {print int($2 / 1024)}' /proc/meminfo)"
cpu_cores="$(nproc)"
disk_available_gb="$(df -Pk . | awk 'NR == 2 {print int($4 / 1024 / 1024)}')"

status=0

echo "DateNoCold server resource check"
echo "CPU cores: ${cpu_cores}"
echo "Memory total: ${mem_total_mb} MB"
echo "Memory available: ${mem_available_mb} MB"
echo "Disk available here: ${disk_available_gb} GB"

if ! command -v docker >/dev/null 2>&1; then
  echo "FAIL: docker command not found"
  status=1
else
  echo "Docker: $(docker --version)"
fi

if ! docker compose version >/dev/null 2>&1; then
  echo "FAIL: docker compose is not available"
  status=1
else
  echo "Docker Compose: $(docker compose version)"
fi

if [ "${mem_total_mb}" -lt 1024 ]; then
  echo "FAIL: total memory is below 1 GB. This is not enough for Java + PostgreSQL."
  status=1
elif [ "${mem_total_mb}" -lt 2048 ]; then
  echo "WARN: total memory is below 2 GB. Use JAVA_OPTS=-Xms128m -Xmx384m or -Xms128m -Xmx512m and add swap."
else
  echo "OK: memory is suitable for normal deployment."
fi

if [ "${mem_available_mb}" -lt 700 ]; then
  echo "WARN: available memory is below 700 MB. Stop unused services or add swap before starting."
fi

if [ "${cpu_cores}" -lt 1 ]; then
  echo "FAIL: at least 1 CPU core is required."
  status=1
elif [ "${cpu_cores}" -lt 2 ]; then
  echo "WARN: 1 CPU core can run the service, but builds and bursts will be slower."
else
  echo "OK: CPU is suitable."
fi

if [ "${disk_available_gb}" -lt 5 ]; then
  echo "FAIL: available disk is below 5 GB."
  status=1
elif [ "${disk_available_gb}" -lt 10 ]; then
  echo "WARN: disk is below 10 GB. Runtime can work, but image builds and backups may be tight."
else
  echo "OK: disk is suitable."
fi

if [ "${status}" -eq 0 ]; then
  echo "Result: usable. Start with docker compose after editing server/.env."
else
  echo "Result: not ready. Fix the FAIL items before deployment."
fi

exit "${status}"
