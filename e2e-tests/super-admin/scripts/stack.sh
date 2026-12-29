#!/usr/bin/env bash
# ============================================================================
# The stack of the super-admin end-to-end suite: a new installation of the standalone host, without any administrator.
#
#   stack.sh up      starts the containers of docker-compose.yml and the host; returns once the host is ready
#   stack.sh down    ends the host, and removes the containers, the keys and the host's log
#
# CI and a developer's machine use the same script. It runs the newest jar that `mvn package` has built, or the one that
# HOST_JAR names. The keys, the setup code and the operator's key are random and kept in .stack/, which git ignores; the
# tests read them there.
# ============================================================================
set -euo pipefail

suite=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
host_module=$suite/../../packages/@brix/enterprise-host/host-shell-standalone
stack=$suite/.stack

# As in tests/constants.ts. Give others when something else on this machine has them.
backend_port=${BACKEND_PORT:-8081}
management_port=${MANAGEMENT_PORT:-9081}
origin=http://localhost:${FRONTEND_PORT:-3001}

# Every checkout has containers of its own, so none ends those of another one.
containers() {
  docker compose --project-name "brix-e2e-$(printf %s "$suite" | cksum | cut -d' ' -f1)" -f "$suite/docker-compose.yml" "$@"
}

fail() {
  echo "$1" >&2
  exit 1
}

host_runs() {
  kill -0 "$(cat "$stack/host.pid")" 2>/dev/null
}

down() {
  # Only if that process is still a host: its number may belong to another one by now.
  if pkill -F "$stack/host.pid" -f -- --management.server.port= 2>/dev/null; then
    for _ in $(seq 60); do
      host_runs || break
      sleep 1
    done
  fi
  containers down --volumes
  rm -rf "$stack"
}

make_secrets() {
  umask 077
  mkdir "$stack"
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$stack/jwt.pem"
  openssl pkey -in "$stack/jwt.pem" -pubout -out "$stack/jwt.pub.pem"
  openssl rand -base64 32 >"$stack/mfa-key"
  openssl rand -hex 24 >"$stack/setup-code"
  openssl rand -hex 24 >"$stack/operator-key"
}

start_containers() {
  containers up --detach --wait && return
  containers logs --tail 50 >&2
  fail "The containers have not started. The end of their logs is above."
}

start_host() {
  local operator_hash
  operator_hash=$(tr -d '\n' <"$stack/operator-key" | openssl dgst -sha256 -r | cut -d' ' -f1)
  # An environment of its own: what this shell exports, such as the address of another database, does not reach the host.
  env -i PATH="$PATH" HOME="$HOME" LANG="${LANG:-C.UTF-8}" \
    SPRING_PROFILES_ACTIVE=standalone \
    DB_HOST=127.0.0.1 DB_PORT=55432 DB_NAME=brix_platform DB_USERNAME=brix DB_PASSWORD=brix_local_e2e \
    REDIS_HOST=127.0.0.1 REDIS_PORT=56379 \
    KAFKA_BOOTSTRAP_SERVERS=127.0.0.1:59092 \
    BRIX_INFRA_MINIO_ENABLED=false \
    SPRING_MAIL_HOST=127.0.0.1 SPRING_MAIL_PORT=51025 \
    SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=false SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=false \
    BRIX_INFRA_EMAIL_SMTP_FROM=e2e@example.test \
    BRIX_IDENTITY_PROVIDER_ENABLED=true BRIX_IDENTITY_PROVIDER_ISSUER="$origin" \
    BRIX_PLATFORM_ADMIN_SETUP_BASE_URL="$origin/platform/setup" \
    BRIX_BOOTSTRAP_SUPER_ADMIN_SETUP_CODE="$(cat "$stack/setup-code")" \
    BRIX_PLATFORM_MFA_ENCRYPTION_KEY="$(cat "$stack/mfa-key")" \
    PLATFORM_SECURITY_JWT_PRIVATE_KEY_PATH="file:$stack/jwt.pem" \
    PLATFORM_SECURITY_JWT_PUBLIC_KEY_PATH="file:$stack/jwt.pub.pem" \
    BRIX_RUNTIME_SHELL_TRUSTED_PROXIES=127.0.0.1 \
    BRIX_RUNTIME_SHELL_OPERATORS="e2e:$operator_hash" \
    java -Xmx1536m -jar "$1" --server.port="$backend_port" --management.server.port="$management_port" \
    >"$stack/host.log" 2>&1 &
  echo $! >"$stack/host.pid"
}

# Its own log first: on a machine with another host, that one would answer on the port. The plugins start after that line.
is_ready() {
  grep -q 'Started ShellApplication' "$stack/host.log" &&
    curl --fail --silent --max-time 5 --output /dev/null "http://127.0.0.1:$management_port/actuator/health/readiness"
}

wait_for_host() {
  for _ in $(seq 150); do
    host_runs || break
    if is_ready; then
      echo "The host is ready."
      return
    fi
    sleep 2
  done
  tail -n 100 "$stack/host.log" >&2
  fail "The host has stopped, or is not ready after 5 minutes. The end of its log is above."
}

case ${1:-} in
  up)
    jar=${HOST_JAR:-$(ls -t "$host_module"/target/host-shell-standalone-*-exec.jar 2>/dev/null | head -1 || true)}
    [ -f "$jar" ] || fail "There is no jar of the host: build it with mvn package, or name one in HOST_JAR."
    # The containers may still be there when .stack/ is not, as after git clean.
    [ ! -e "$stack" ] && [ -z "$(containers ps --all --quiet)" ] || fail "There is a stack already; stack.sh down removes it."
    make_secrets
    start_containers
    echo "The host is $jar"
    start_host "$jar"
    wait_for_host
    ;;
  down) down ;;
  *)
    echo "usage: stack.sh up|down" >&2
    exit 2
    ;;
esac
