#!/usr/bin/env bash
# Publica no Cloud Run + Firebase Hosting. Rode no Google Cloud Shell (shell.cloud.google.com).
# Uso: PROJECT_ID=meu-projeto bash deploy/gratis.sh
# Pode rodar de novo a cada atualização: os segredos só são pedidos na primeira vez.
set -euo pipefail
cd "$(dirname "$0")/.."

PROJECT_ID="${PROJECT_ID:?Informe o projeto: PROJECT_ID=meu-projeto bash deploy/gratis.sh}"
REGION=us-east1            # faz parte da cota gratuita; igual à de frontend/firebase.json
SERVICE=ljv-backend        # igual ao de frontend/firebase.json
REPO=cloud-run-source-deploy
ORIGINS="https://$PROJECT_ID.web.app,https://$PROJECT_ID.firebaseapp.com,https://ljvconstrucao.com.br,https://www.ljvconstrucao.com.br"
gc() { gcloud --project "$PROJECT_ID" --quiet "$@"; }

echo "==> Ativando serviços"
gc services enable run.googleapis.com cloudbuild.googleapis.com artifactregistry.googleapis.com \
  secretmanager.googleapis.com cloudscheduler.googleapis.com firebase.googleapis.com firebasehosting.googleapis.com

SA="$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')-compute@developer.gserviceaccount.com"
gc projects add-iam-policy-binding "$PROJECT_ID" --member "serviceAccount:$SA" \
  --role roles/run.builder --condition None >/dev/null

segredo() { # nome, texto, tamanho mínimo, prefixo
  if [[ -z "$(gc secrets versions list "$1" --filter state=ENABLED --format 'value(name)' 2>/dev/null)" ]]; then
    local valor
    read -rsp "$2: " valor; echo
    [[ ${#valor} -ge $3 && "$valor" == "$4"* ]] || { echo "Valor inválido para $1."; exit 1; }
    gc secrets describe "$1" >/dev/null 2>&1 || gc secrets create "$1" --replication-policy automatic
    printf %s "$valor" | gc secrets versions add "$1" --data-file=-
  fi
  gc secrets add-iam-policy-binding "$1" --member "serviceAccount:$SA" \
    --role roles/secretmanager.secretAccessor >/dev/null
}
segredo ljv-database-url "Connection string do Neon (postgresql://...)" 20 postgres
segredo ljv-admin-password "Senha inicial do admin (mínimo 12 caracteres)" 12 ""

echo "==> Repositório de imagens (mantém só as 2 últimas, para caber na cota)"
gc artifacts repositories describe "$REPO" --location "$REGION" >/dev/null 2>&1 ||
  gc artifacts repositories create "$REPO" --location "$REGION" --repository-format docker
gc artifacts repositories set-cleanup-policies "$REPO" --location "$REGION" \
  --policy deploy/limpeza-imagens.json --no-dry-run >/dev/null

echo "==> Publicando o backend"
# max-instances=1: a sessão de login fica na memória, e isso também limita o gasto.
gc run deploy "$SERVICE" --source backend --region "$REGION" --allow-unauthenticated \
  --cpu 1 --memory 1Gi --cpu-boost --cpu-throttling --min-instances 0 --max-instances 1 --timeout 60 \
  --set-secrets "DATABASE_URL=ljv-database-url:latest,APP_ADMIN_PASSWORD=ljv-admin-password:latest" \
  --set-env-vars "^;^SPRING_PROFILES_ACTIVE=prod;SESSION_COOKIE_NAME=__session;SESSION_COOKIE_SECURE=true;HIKARI_MIN_IDLE=0;APP_CORS_ALLOWED_ORIGINS=$ORIGINS"

echo "==> Aquecimento a cada 10 minutos (não acessa o banco)"
URL="$(gc run services describe "$SERVICE" --region "$REGION" --format 'value(status.url)')"
ACAO=create
gc scheduler jobs describe ljv-aquecer --location "$REGION" >/dev/null 2>&1 && ACAO=update
gc scheduler jobs "$ACAO" http ljv-aquecer --location "$REGION" --schedule "*/10 * * * *" \
  --http-method GET --uri "$URL/api/actuator/health/liveness" --attempt-deadline 60s >/dev/null

echo "==> Publicando o frontend"
cd frontend
npm ci
npm run build
FB=(npx -y firebase-tools@latest)
"${FB[@]}" login --no-localhost
"${FB[@]}" projects:addfirebase "$PROJECT_ID" || echo "(o Firebase já estava ativo; seguindo)"
"${FB[@]}" deploy --only hosting --project "$PROJECT_ID"

echo
echo "Pronto: https://$PROJECT_ID.web.app  (usuário: admin)"
