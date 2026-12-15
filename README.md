# Petshop — backend

API em Java 21 e Spring Boot 4.2.0, com Maven, PostgreSQL, JPA, Bean Validation, Flyway e OpenAPI. Sem front-end.

## Entregas

1. Base e banco: infraestrutura, configuração da capacidade, documentação e testes.
2. Tutores e pets: DTOs, paginação, erros globais e desativação sem apagar histórico.
3. Serviços e agendamentos: duração, preço histórico, situações e controle transacional de conflitos.
4. **Segurança (atual):** JWT, hash de senhas e perfis ADMIN/ATENDENTE.

Cadastros e agendamentos exigem autenticação JWT. O servidor e o banco escutam localmente por padrão. O código antigo em `src/Main.java` e o formulário permanecem como referência, fora das pastas compiladas pelo Maven; não fazem parte da API.

## Pré-requisitos

- JDK 21 e `java` no PATH.
- Docker com Compose v2, em execução com contêineres Linux.
- Acesso à internet no primeiro build para baixar o Maven e dependências. Não é necessário instalar Maven: use o Wrapper incluído.

## Rodar no PowerShell

```powershell
Copy-Item .env.example .env
```

Edite `.env`: preencha `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_NOME`, `ADMIN_EMAIL` e `ADMIN_SENHA`. A senha inicial deve ter entre 12 e 128 caracteres. O arquivo é ignorado pelo Git. Não publique senhas, tokens ou chaves.

Para gerar a chave JWT no PowerShell, execute e copie o resultado para `JWT_SECRET`:

```powershell
$jwtBytes = New-Object byte[] 32
$gerador = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$gerador.GetBytes($jwtBytes)
$gerador.Dispose()
[Convert]::ToBase64String($jwtBytes)
```

A chave não é gerada automaticamente pela aplicação: mantenha-a entre reinicializações. Trocar a chave invalida os tokens existentes. Os campos `ADMIN_*` são usados somente quando o banco ainda não possui usuários; depois do primeiro acesso, remova-os do `.env` e das variáveis do processo. Alterá-los não redefine a senha de um usuário existente.

```powershell
# O Compose lê .env automaticamente; a aplicação Java usa variáveis de ambiente.
# Carregue somente as chaves do arquivo, sem executar seu conteúdo.
Get-Content .env | ForEach-Object {
    if ($_ -match '^([A-Z][A-Z0-9_]*)=(.*)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}

docker compose up -d --wait
.\mvnw.cmd spring-boot:run
```

Use valores sem aspas no `.env`. O carregamento acima define as variáveis antes de subir o banco, preservando também senhas com `$`.

- Saúde: http://localhost:8080/actuator/health
- Swagger: http://localhost:8080/swagger-ui/index.html
- Contrato OpenAPI: http://localhost:8080/v3/api-docs

O Swagger documenta os cadastros e agendamentos e permite enviar requisições.

## Autenticação e permissões

Faça `POST /api/v1/autenticacao/login` com `email` e `senha` do administrador configurado. A resposta contém `token`, `tipo` (Bearer) e `expiraEm`. No Swagger, clique **Authorize** e cole apenas o token. Nas requisições HTTP, envie `Authorization: Bearer <token>`.

| Operação | ADMIN | ATENDENTE |
| --- | --- | --- |
| Tutores e pets: cadastrar, consultar, editar e desativar | Sim | Sim |
| Agendamentos: criar, consultar, reagendar, cancelar e concluir | Sim | Sim |
| Serviços: consultar | Sim | Sim |
| Serviços: cadastrar, editar e desativar | Sim | Não |
| Usuários: cadastrar, consultar e desativar | Sim | Não |

Login, documentação Swagger e saúde são públicos. As demais rotas não listadas são bloqueadas. Sem autenticação válida, a API retorna 401; sem permissão, 403, ambos em `application/problem+json`.

Endpoints pessoais:

- `GET /api/v1/autenticacao/me`: dados do usuário autenticado.
- `PATCH /api/v1/autenticacao/senha`: recebe `senhaAtual` e `novaSenha` (12 a 128 caracteres); retorna 204 e exige novo login.
- `POST /api/v1/autenticacao/sair`: retorna 204 e revoga todos os tokens do usuário, em todos os dispositivos.

Somente ADMIN pode usar `/api/v1/usuarios`: POST recebe `nome`, `email`, `senha` e `perfil` (`ADMIN` ou `ATENDENTE`); GET lista com `pagina`/`tamanho`; GET `/{id}` consulta; PATCH `/{id}/desativar` desativa. Não existe cadastro público. E-mails de acesso são únicos e normalizados em minúsculas. Não é permitido desativar o próprio acesso nem o último administrador ativo.

Senhas usam PBKDF2 com salt aleatório; somente o hash é persistido. JWT usa HS256 com chave Base64 de pelo menos 32 bytes, valida assinatura, emissor, audiência e expiração. A duração padrão é 15 minutos, configurável de 1 a 60 por `JWT_EXPIRACAO_MINUTOS`. O validador admite a tolerância padrão do Spring para diferença entre relógios. Não há refresh token: após expirar, faça login novamente.

A API não usa sessão ou cookies de autenticação. Cada token é conferido contra o cadastro atual: desativação, troca de senha e logout revogam os tokens para as próximas requisições. Dados de senha/hash não aparecem nos DTOs de resposta. Use HTTPS quando disponibilizar a API fora do ambiente local.

## Cadastros

As duas bases são `/api/v1/tutores` e `/api/v1/pets`:

| Método e caminho | Resultado |
| --- | --- |
| `POST /` | Cadastra e retorna 201 com DTO e cabeçalho Location |
| `GET /{id}` | Consulta inclusive registros inativos |
| `GET /?pagina=0&tamanho=20` | Lista em ordem de ID, com paginação |
| `PUT /{id}` | Substitui dados cadastrais, sem alterar o estado ativo |
| `PATCH /{id}/desativar` | Desativa, retorna 204 e preserva os registros |

Os IDs são UUIDs. `pagina` começa em zero; `tamanho` aceita 1 a 100. Sem filtro `ativo`, a lista inclui ativos e inativos; use `ativo=true` ou `ativo=false`. Pets também aceitam `tutorId`. O envelope contém `conteudo`, `pagina`, `tamanho`, `totalElementos` e `totalPaginas`.

Exemplo de tutor:

```json
{"nome":"É","telefone":"11999991234","email":"tutor@exemplo.com","endereco":"Rua São José, 10"}
```

Exemplo de pet (substitua `tutorId` pelo ID criado):

```json
{"nome":"Ló","especie":"Cão","raca":"SRD","dataNascimento":"2023-05-10","peso":4.250,"observacoes":"Alergia a produto perfumado","tutorId":"00000000-0000-0000-0000-000000000000"}
```

Nome e espécie do pet são obrigatórios; raça, nascimento, peso e observações podem ser desconhecidos (`null`). Peso, quando informado, deve ser positivo, em kg, com até 3 casas decimais e 5 dígitos inteiros. Nascimento não pode estar no futuro. Os campos do tutor são obrigatórios; nomes curtos e acentuados são aceitos. E-mail não é exclusivo: tutores podem compartilhar contato.

Desativar tutor não desativa automaticamente seus pets nem remove vínculos. Novos pets e transferências exigem tutor ativo. É permitido corrigir dados existentes mantendo um tutor inativo. Desativação repetida é idempotente; não há endpoint de exclusão física. Novos agendamentos e reagendamentos exigem pet, tutor e serviço ativos.

Erros seguem `application/problem+json`: 400 para entrada inválida, 404 para ID inexistente e 409 para conflito. Falhas de validação do corpo incluem `campos`. Entidades e detalhes internos do banco não são expostos.

Para encerrar o banco preservando os dados: `docker compose down`. O volume `postgres_dados` mantém os dados entre reinicializações. Não use `down -v` se quiser preservá-los. Alterar a senha no `.env` não altera a senha de um banco já inicializado.

## Serviços e agendamentos

Serviços usam `/api/v1/servicos`, com os mesmos métodos de cadastro, consulta, paginação, edição e desativação. Corpo de POST/PUT:

```json
{"nome":"Banho","preco":65.00,"duracaoMinutos":60}
```

Preço não negativo (até 8 dígitos inteiros e 2 decimais); duração de 1 a 1440 minutos. Editar preço ou duração não altera agendamentos já registrados. Desativar serviço preserva o histórico.

Agendamentos usam `/api/v1/agendamentos`:

| Método e caminho | Operação |
| --- | --- |
| `POST /` | Agendar; retorna 201 e Location |
| `GET /{id}` | Consultar |
| `GET /` | Paginar; filtros opcionais `petId` e `situacao` |
| `PATCH /{id}/reagendar` | Alterar horário, preservando valor e duração |
| `PATCH /{id}/cancelar` | Cancelar e liberar capacidade |
| `PATCH /{id}/concluir` | Concluir após o início do atendimento |

Corpo de criação (substitua os IDs e escolha uma data futura):

```json
{"petId":"00000000-0000-0000-0000-000000000000","servicoId":"00000000-0000-0000-0000-000000000000","dataHora":"2027-01-20T10:00:00-03:00","valorCobrado":60.00}
```

`valorCobrado` é opcional; quando omitido, usa o preço atual do serviço. Reagendamento recebe apenas `{"dataHora":"2027-01-20T11:00:00-03:00"}`. Entrada exige fuso explícito (por exemplo `-03:00` para São Paulo); respostas e armazenamento usam UTC. Datas passadas e conflitos retornam 409.

Situações: `AGENDADO`, `CONCLUIDO`, `CANCELADO`. Apenas AGENDADO pode ser reagendado ou mudar de situação. Repetir cancelamento ou conclusão é idempotente; concluídos não podem ser cancelados, e cancelados não podem ser concluídos. Concluir antes do fim previsto mantém o intervalo reservado até o fim, para não alterar a duração contratada.

O limite padrão é **5 atendimentos simultâneos no petshop inteiro**, configurável em `AGENDA_CAPACIDADE_SIMULTANEA`. Intervalos são `[início, fim)`: outro atendimento pode começar exatamente quando um termina. O mesmo pet não pode ter sobreposição. Cancelados não ocupam capacidade. O algoritmo verifica o pico simultâneo em todo o intervalo, sem contar como simultâneos atendimentos que não se sobrepõem entre si.

Todas as gravações de agenda bloqueiam a mesma linha de `controle_agenda` no PostgreSQL, dentro da transação; isso evita que requisições concorrentes reservem a última vaga. O bloqueio funciona entre instâncias da API ligadas ao mesmo banco. Todas devem usar a mesma capacidade configurada. Reduzir o limite não cancela reservas existentes. Esta primeira versão usa capacidade global, sem escala de funcionários ou horário de funcionamento.

## Testes e build

```powershell
.\mvnw.cmd test     # Testes unitários; não precisa de Docker
.\mvnw.cmd verify   # Inclui integração com PostgreSQL real via Testcontainers
.\mvnw.cmd '-Dmaven.test.skip=true' compile # Somente compilação, sem testes
.\mvnw.cmd '-Dmaven.test.skip=true' package # Gera o JAR sem compilar/executar testes
```

Os testes de integração criam banco descartável e credenciais próprias: não usam o banco de desenvolvimento nem exigem `.env`. Sem Docker, `verify` deve falhar, em vez de omitir testes silenciosamente. O JAR é gerado em `target/petshop-0.0.1-SNAPSHOT.jar`.

Para apenas compilar ou gerar o JAR, basta Java 21 e internet no primeiro build; Docker e variáveis de ambiente só são necessários ao executar a aplicação (ou os testes de integração). A etapa de segurança foi implementada sem executar compilação ou testes, conforme solicitado.

JUnit Jupiter foi fixado na linha 5, conforme solicitado; Mockito testa regras dos serviços, e MockMvc verifica o contrato HTTP e validações. Como a extensão de testes do Spring Framework 7 exige APIs do JUnit 6, o teste de integração inicia a aplicação diretamente, sem `SpringExtension`/`@SpringBootTest`. Testcontainers verifica migrações, saúde, OpenAPI e o fluxo de cadastro/desativação/paginação no PostgreSQL.

## Decisões

- **Por funcionalidade:** cada domínio possui `controller`, `service`, `repository`, DTOs e entidades. O controller recebe HTTP, o service aplica regras, e o repository acessa os dados.
- **Migrações:** Flyway controla a evolução do banco; Hibernate apenas valida o mapeamento (`ddl-auto: validate`). V1 prepara o schema; V2 cria tutores e pets; V3 cria serviços e agendamentos; V4 cria usuários e controle de cadastro. Chaves estrangeiras protegem os vínculos. Não editar migrações já aplicadas: criar uma nova.
- **Concorrência:** transações e campo de versão protegem alterações de registros; o vínculo de pet e a desativação de tutor usam bloqueio no mesmo tutor para evitar verificações simultâneas inconsistentes.
- **Capacidade:** `AGENDA_CAPACIDADE_SIMULTANEA=5`, alterável por ambiente e aplicada ao reiniciar. Zero e negativos impedem a inicialização.
- **Histórico:** valor cobrado e duração são copiados para o atendimento. Desativar cadastros não exclui nem cancela seus agendamentos existentes; cancelamento é explícito.
- **Datas:** entrada com offset explícito, instantes persistidos em UTC e comparação na precisão de microssegundos do PostgreSQL.

Cinco é uma decisão inicial do projeto, não uma recomendação universal de operação. A capacidade real depende da equipe e dos recursos. Caso necessário, evoluiremos para disponibilidade por profissional ou equipamento, sem incluir esse domínio antecipadamente.

Referências consultadas:

- [Spring Security: JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html)
- [Spring Security: armazenamento de senhas](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)

- [MoeGo: disponibilidade, duração e capacidade](https://help.moego.pet/en/articles/13603643-online-booking-grooming-availability-setting)
- [Alaga: capacidade por equipe](https://alaga.io/help/article/staff-capacity-dogs-at-once)
- [Spring Boot: requisitos](https://docs.spring.io/spring-boot/system-requirements.html)
- [Springdoc: compatibilidade](https://springdoc.org/)
