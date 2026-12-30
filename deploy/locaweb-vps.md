# Deploy na VPS Locaweb (4GB) — sem compilar na VPS

> A VPS antiga foi desativada. O deploy atual é gratuito: veja [`gratis.md`](gratis.md).
> Este guia serve só se um dia houver outra VPS.

A VPS **não aguenta** Maven/Node no build. Compilar trava a máquina (SSH some).

## Caminho recomendado agora: build no Mac → envia imagens

### No Mac (com Docker Desktop instalado)

```bash
cd ~/caminho/do/ljv-construcao
git pull origin main
VPS=root@IP_DA_VPS bash deploy/ship-from-mac.sh
```

Isso:
1. Compila backend + frontend **no Mac**
2. Envia as imagens por SSH para `IP_DA_VPS`
3. Sobe Postgres + app na VPS

Login: http://IP_DA_VPS/login → `admin` / senha definida em `APP_ADMIN_PASSWORD`

### Na VPS (só se as imagens já estiverem lá)

```bash
cd /opt/ljv-construcao
git pull origin main
bash deploy/up-prod.sh
```

## DNS (Registro.br)

| Tipo | Nome | Dados |
|------|------|--------|
| A | `@` | `IP_DA_VPS` |
| A | `www` | `IP_DA_VPS` |

## Depois: imagens pelo GitHub Actions (GHCR)

A cada push na `main`, o workflow gera imagens em:

- `ghcr.io/eduardofalmeida/ljv-construcao-backend:latest`
- `ghcr.io/eduardofalmeida/ljv-construcao-frontend:latest`

No `.env.prod` da VPS:

```text
BACKEND_IMAGE=ghcr.io/eduardofalmeida/ljv-construcao-backend:latest
FRONTEND_IMAGE=ghcr.io/eduardofalmeida/ljv-construcao-frontend:latest
GHCR_USER=eduardofalmeida
GHCR_TOKEN=seu_pat_com_read_packages
```

Depois: `bash deploy/up-prod.sh`

## NÃO faça na VPS

- `docker compose ... build backend`
- `bash deploy/build-backend.sh`
- `mvn package`

Isso estoura a RAM de 4GB.

## Comandos úteis

```bash
ssh root@IP_DA_VPS
cd /opt/ljv-construcao
docker compose -f docker-compose.prod.yml --env-file .env.prod ps
docker logs -f ljv-backend
```
