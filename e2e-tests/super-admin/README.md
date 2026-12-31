# Super-admin end-to-end suite

A Playwright suite that goes the platform administrator's way through a **new installation** of the standalone host: the
first administrator is created with the setup code, registers a passkey on the hosted page and signs in with it, creates a
tenant and invites its first owner, and confirms with the passkey when the login was too long ago for that.

## What is where

| Path | Content |
|---|---|
| `scripts/stack.sh` | starts and ends the installation: the containers, the keys, the host |
| `docker-compose.yml` | the containers: Postgres, Redis, Kafka, Mailpit; reachable from this machine only |
| `playwright.config.ts` | Playwright, which also starts the dev server of the console |
| `tests/first-administrator.setup.ts` | runs first; the tests sign in with its passkey |
| `tests/administrator.ts` | the passkey device, the setup and the login |
| `tests/constants.ts` | every port, address, route and selector |
| `.stack/` | what belongs to the running installation: random keys, the passkey, the host's log; not in git |

## On your machine

Needed: Linux or macOS with Bash, curl and OpenSSL; Docker, JDK 17, Maven, Node 20, pnpm 8; and brix checked out and built
next to this repository, the hosted login pages (`platform-hosted-login-web`) before Maven. The steps are those of
`.github/workflows/e2e.yml`.

```bash
mvn package -DskipTests -pl packages/@brix/enterprise-host/host-shell-standalone -am
pnpm --filter @brix/super-admin-e2e run install-browsers
pnpm --filter @brix/super-admin-e2e run stack:up
pnpm --filter @brix/super-admin-e2e run test
pnpm --filter @brix/super-admin-e2e run stack:down
```

- The tests can run again on the same installation, also after a failure.
- `BACKEND_PORT`, `MANAGEMENT_PORT` and `FRONTEND_PORT` move the host and the console away from 8081, 9081 and 3001. Set
  them for every command. The ports of the containers are fixed: a machine has one installation at a time.
- `HOST_JAR` names another jar than the newest one in the host's `target/`.

## In CI

`.github/workflows/e2e.yml` runs the suite on pushes to `main` that touch it or the hosts, every night and by hand. A
failure fails the run. The report and the host's log are attached to it.

## Conventions

- No test holds a port, address, route or selector of its own: they are in `tests/constants.ts`.
- The console is driven by `data-testid`, the hosted pages by the texts a person reads.
- A test creates the data it needs, under a name of its own.
- The tests act through the pages.
- A test that needs somebody signed in signs in itself. The host asks for the passkey again one minute after that, before it
  creates or invites anything: the shortest time that it can be told, where the usual one is five minutes.
