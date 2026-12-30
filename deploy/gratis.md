# Deploy gratuito: Firebase Hosting + Cloud Run + Neon

| Parte | Serviço |
|---|---|
| Frontend, domínio e HTTPS | Firebase Hosting |
| Backend | Google Cloud Run (`us-east1`, 1 instância no máximo) |
| Banco | Neon |
| Backup | GitHub Actions, diário, criptografado, guardado por 30 dias |

**Custo:** R$ 0 dentro das cotas gratuitas. O Google exige cartão cadastrado e cobra o que
passar da cota, então crie o alerta do passo 2.

**Espera:** uma tarefa chama o backend a cada 10 minutos para ele ficar pronto. O Google pode
reiniciá-lo mesmo assim: nesse caso o primeiro acesso espera o Java subir e é preciso entrar de novo.

## Primeira vez

1. **Neon** (neon.com): crie o projeto na região **AWS US East** e copie a connection string.
2. **Google Cloud** (console.cloud.google.com): crie um projeto, ative o faturamento e, em
   *Faturamento > Orçamentos e alertas*, crie um orçamento de R$ 5. O alerta avisa, mas não bloqueia.
3. Abra o **Cloud Shell** (shell.cloud.google.com) e rode:

   ```bash
   git clone https://github.com/eduardofalmeida/ljv-construcao.git && cd ljv-construcao
   PROJECT_ID=id-do-seu-projeto bash deploy/gratis.sh
   ```

   Ele pede a connection string e a senha inicial do admin; nada disso vai para o Git.
4. Entre em `https://id-do-seu-projeto.web.app` com `admin` e a senha escolhida.
5. **Domínio:** Firebase > Hosting > *Adicionar domínio personalizado*, e copie os registros
   indicados para o Registro.br. Apague os que apontavam para a VPS antiga.
6. **Backup:** no GitHub, *Settings > Secrets and variables > Actions*, crie `BACKUP_DATABASE_URL`
   (connection string direta, sem `-pooler`) e `BACKUP_PASSPHRASE` (20+ caracteres, guardada também
   fora do GitHub). Depois rode *Actions > Backup do banco > Run workflow*.
   Deixe o repositório **privado**: em repositório público, outras pessoas podem baixar o arquivo
   criptografado.

## Atualizar

No Cloud Shell, dentro da pasta: `git pull` e rode o mesmo comando do passo 3.

## Restaurar um backup

Baixe o arquivo em *Actions*, extraia o zip e restaure em um banco **vazio**:

```bash
gpg -o ljv.dump -d ljv.dump.gpg
pg_restore --no-owner --no-acl --exit-on-error -d "CONNECTION_STRING" ljv.dump
```

O `pg_restore` precisa ser da versão 18 ou mais nova.
