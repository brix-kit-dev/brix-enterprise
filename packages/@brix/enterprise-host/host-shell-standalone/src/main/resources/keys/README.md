# JWT keys

The host signs its access tokens with an RSA key and checks them with the public half (RS256). It reads two PEM files:

| File | Setting | Environment variable | Default |
|------|---------|----------------------|---------|
| Private key (PKCS#8) | `platform.security.jwt.private-key-path` | `PLATFORM_SECURITY_JWT_PRIVATE_KEY_PATH` | `classpath:keys/private.pem` |
| Public key | `platform.security.jwt.public-key-path` | `PLATFORM_SECURITY_JWT_PUBLIC_KEY_PATH` | `classpath:keys/public.pem` |

**Never commit a key, and never put one into an image.**

## Local development

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out private.pem
openssl rsa -in private.pem -pubout -out public.pem
```

Put both files into this directory, where git ignores them. With Docker, `scripts/docker-rebuild.sh --init-env` makes a
pair, mounts it into the container and sets the two variables.

## Production

Keep the pair in a secrets manager, mount it into the container as files, and set the two variables to where they are,
for example `file:/run/secrets/brix-jwt/private.pem`. Rotate the pair by your security policy.
