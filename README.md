# GestCafé Capote

Sistema de gestão para a Fazenda Capote (terrenos, safras, produção, estoque, insumos,
funcionários, financeiro, relatórios e clima). Aplicativo **desktop**, **100% local**:
funciona sem internet, com o banco de dados na própria máquina.

Projeto de extensão do Instituto Infnet.

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Build | Maven (multi-módulo) via Maven Wrapper (`mvnw.cmd`) |
| Interface | JavaFX 21 + FXML + CSS |
| Backend (dentro do app) | Spring Boot 3.5 sem servidor web (injeção de dependência, JPA, transações) |
| Banco | PostgreSQL 16 (Docker no desenvolvimento; embutido no instalador) |
| Testes | JUnit 5, Mockito, AssertJ (Testcontainers a partir da Parte 5) |

## Estrutura

```
gestcafe-capote/
├── pom.xml              # pom pai: Java 21 e versões centralizadas
├── mvnw / mvnw.cmd      # Maven Wrapper (não precisa instalar o Maven)
├── docker-compose.yml   # postgres-local (5433) + pgAdmin (5050), só para desenvolvimento
├── .env.example         # modelo das variáveis do Docker (copie para .env)
├── core/                # entidades, enums, DTOs e regras de negócio
└── desktop/             # aplicativo JavaFX + Spring
```

## Pré-requisitos

- **JDK 21** (`java -version` deve mostrar 21)
- **Docker Desktop** aberto
- **VS Code** com as extensões recomendadas (o VS Code sugere ao abrir a pasta):
  Extension Pack for Java, Spring Boot Extension Pack, Container Tools
- Não precisa instalar o Maven: use `.\mvnw.cmd` (ele baixa o Maven 3.9.16 na primeira vez)

## Primeira vez

No PowerShell, na pasta do projeto:

```powershell
# 1. Variáveis do Docker
Copy-Item .env.example .env

# 2. Sobe o banco e o pgAdmin (espera ficarem saudáveis)
docker compose up -d --wait

# 3. Compila, roda os testes e instala os módulos no repositório local do Maven
.\mvnw.cmd install

# 4. Abre o aplicativo
.\mvnw.cmd -pl desktop javafx:run
```

Na primeira vez (banco vazio) aparece o **Primeiro acesso**: crie o usuário administrador
e **anote o código de recuperação de senha** mostrado em seguida. Nas próximas vezes
aparece o **Login**. Depois de entrar, o sistema abre no Dashboard, com o menu lateral.

As tabelas do banco são criadas automaticamente pelo Flyway ao abrir o app
(scripts em `db/src/main/resources/db/migration`).

## Dia a dia

| Quero... | Comando |
|---|---|
| Ligar o banco | `docker compose up -d --wait` |
| Ver se está tudo de pé | `docker compose ps` (procure `healthy`) |
| Rodar os testes | `.\mvnw.cmd test` (o Docker precisa estar aberto: os testes de integração criam um PostgreSQL descartável) |
| Abrir o app | `.\mvnw.cmd install -DskipTests` e depois `.\mvnw.cmd -pl desktop javafx:run` |
| Abrir pelo VS Code | aba *Run and Debug* → **Desktop (dev)** (F5 já roda com debug) |
| Ver o banco no navegador | <http://localhost:5050> → servidor "GestCafé - banco local (dev)" (senha: a do `.env`) |
| Desligar o banco | `docker compose down` (os dados ficam guardados) |
| Apagar o banco e começar do zero | `docker compose down -v` |

> Por que `install` antes do `javafx:run`? O desktop usa o módulo `core`. Rodando só o
> desktop (`-pl desktop`), o Maven busca o `core` no repositório local (`~/.m2`), então
> ele precisa ter sido instalado lá. Ao mudar algo no `core`, rode `install` de novo.

## Tema visual

- Cores: **somente** em `desktop/src/main/resources/css/tokens.css` (looked-up colors como
  `-gc-vinho`). Os demais CSS e o Java usam só os nomes. O teste `TemaRegrasTest` falha
  se aparecer hex/rgb em outro arquivo.
- Fonte Inter embutida (`resources/fonts`, licença OFL). No Windows, pesos 500/600 são
  famílias separadas: use `-fx-font-family: "Inter SemiBold"` (ou a classe
  `.fonte-semibold`), nunca `-fx-font-weight: 600`.
- No perfil `dev`, o menu lateral ganha o item **Catálogo** (seção Desenvolvimento), com
  todos os componentes.
- Para abrir direto numa tela: `-Dgestcafe.rota.inicial=CATALOGO` (ou TERRENOS, SAFRAS…).

### Capturar o catálogo como imagem

```powershell
.\mvnw.cmd -o -q install -DskipTests
.\mvnw.cmd -o -q -pl desktop dependency:build-classpath "-Dmdep.outputFile=cp.txt"
$cp = "desktop\target\classes;" + (Get-Content desktop\cp.txt -Raw)
java "-Dgestcafe.rota.inicial=CATALOGO" "-Dgestcafe.captura=$PWD\catalogo.png" "-Dgestcafe.captura.sair=true" -cp $cp br.com.gestcafe.desktop.Launcher
```

## Perfis do Spring

- `dev` (padrão): banco do Docker em `localhost:5433`. Credenciais vêm das variáveis de
  ambiente `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `DB_LOCAL_PORTA`, com os
  mesmos valores padrão do `.env.example`.
- `prod`: banco embutido no instalador (a partir da Parte 5).

## Logs

`%USERPROFILE%\.gestcafe\logs\gestcafe.log` (um arquivo por dia, guarda 14 dias).

## Problemas comuns

| Sintoma | Solução |
|---|---|
| "Não foi possível abrir o sistema" ao abrir o app | O Docker está fechado ou o banco não subiu: abra o Docker Desktop e rode `docker compose up -d --wait` |
| `failed to connect to the docker API` | Abra o Docker Desktop e espere ele terminar de iniciar |
| Porta 5433 ou 5050 já em uso | Mude `DB_LOCAL_PORTA`/`PGADMIN_PORTA` no `.env` (e defina `DB_LOCAL_PORTA` igual para o app) |
| `No plugin found for prefix 'javafx'` | O Maven ainda não baixou o plugin: rode com internet `.\mvnw.cmd -pl desktop dependency:resolve-plugins` |
| Sem internet no momento | Depois do primeiro build, dá para rodar offline com `-o`: `.\mvnw.cmd -o -pl desktop javafx:run` |
| Acentos estranhos no console do PowerShell | É só a exibição do console; os arquivos são UTF-8. Opcional: `chcp 65001` |
