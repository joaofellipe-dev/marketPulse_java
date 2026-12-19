# MarketPulse

Projeto de portfólio para coleta e consulta de indicadores financeiros. Esta etapa prepara o ambiente local. A coleta e o dashboard ficam para etapas futuras.

## Ambiente

Use Java 21, Node.js 24 com npm, Docker e Compose v2. O backend inclui o Maven Wrapper. No Linux Mint, os comandos abaixo usam sudo para acessar o Docker.

## Execução local

Abra cada terminal na raiz do repositório.

### 1. Banco e backend

```bash
sudo docker compose -f infra/compose.yaml up -d --wait
cd backend
./mvnw spring-boot:run
```

Confira [a saúde da API](http://localhost:8080/actuator/health). O estado esperado é UP. A raiz da API ainda não tem rota.

O PostgreSQL 16 atende em 127.0.0.1:5432. Banco, usuário e senha padrão são marketpulse, apenas para desenvolvimento local. Os dados ficam no volume marketpulse_pgdata.

O Flyway inicia junto com a aplicação. As futuras migrations SQL ficam em backend/src/main/resources/db/migration. O diretório começa vazio.

### 2. Frontend

```bash
cd frontend
npm ci
npm run dev
```

Abra [a página inicial](http://localhost:5173). Repita npm ci apenas na instalação ou quando mudar o arquivo de lock.

### Verificação

Com o banco ativo, execute na raiz:

```bash
(cd backend && ./mvnw test)
(cd frontend && npm run build)
```

### Encerramento

Use Ctrl+C nos terminais do frontend e do backend. Para parar o banco preservando os dados, execute na raiz:

```bash
sudo docker compose -f infra/compose.yaml down
```

## Credenciais opcionais

Para personalizar as credenciais antes da primeira inicialização, copie .env.example para .env e edite os valores. Use apenas atribuições válidas no Bash. No terminal do backend, a partir da raiz, execute:

```bash
sudo docker compose --env-file .env -f infra/compose.yaml up -d --wait
set -a
source .env
set +a
cd backend
./mvnw spring-boot:run
```

Carregue as mesmas variáveis ao rodar testes. Alterar o arquivo não muda a senha de um banco já inicializado. O backend também aceita DATABASE_URL para substituir a URL JDBC.
