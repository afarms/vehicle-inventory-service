# vehicle-inventory-service

Serviço de cadastro e consulta de modelos e unidades de veículos, em Java 21.
Reserva e disponibilidade serão evoluções futuras. Vendas pertencem a outro serviço.

## Stack e dependências

| Dependência | Finalidade |
| --- | --- |
| Spring Boot 3.5.16 / starter-web | API REST e servidor HTTP |
| starter-validation | Validação dos contratos HTTP |
| starter-data-jpa | Repositórios, Hibernate, transações e optimistic locking |
| PostgreSQL JDBC | Conexão com PostgreSQL |
| Liquibase | Versionamento do schema por migrations SQL |
| springdoc-openapi-starter-webmvc-ui 2.10.1 | OpenAPI e Swagger UI |
| starter-test | JUnit, AssertJ, Mockito e MockMvc |
| ArchUnit 1.4.1 | Verificação automática das dependências entre camadas |
| Testcontainers PostgreSQL/JUnit | Testes de integração opcionais com PostgreSQL real |

As versões transitivas são gerenciadas pelo parent do Spring Boot.
A linha springdoc foi selecionada conforme as [notas oficiais de versão](https://github.com/springdoc/springdoc-openapi/releases).

## Estrutura

```text
src/main/java/com/vehicleinventory/
  VehicleInventoryApplication.java
  vehicle/
    core/
      entity/          # Modelos imutáveis com invariantes e fábricas de cadastro
      valueobject/     # LicensePlate e Price
      enums/           # VehicleStatus
      exception/       # Registro não encontrado
      gateway/         # Contratos de persistência e paginação sem Spring
      usecase/         # Implementações de cadastro e consulta
        inputport/     # Interfaces dos casos de uso e seus contratos de entrada
    interfaceadapter/
      controller/      # Controller Java puro; recebe entradas internas
      dto/             # Representações de saída internas
    presenter/         # Conversão de entidades para DTOs dos adaptadores
    infrastructure/
      configuration/   # Composição dos beans e configuração OpenAPI
      web/             # Rotas, contratos HTTP e tratamento de erros
      persistence/
        adapter/       # Implementações dos gateways
        entity/        # Entidades JPA separadas do domínio
        mapper/        # Conversões JPA/domínio
        repository/    # Repositórios Spring Data
src/main/resources/db/changelog/
  db.changelog-master.yaml
  sql/
    000001_create_vehicle_model.sql
    000002_create_vehicle_unit.sql
```

O pacote `enums` substitui `enum`, pois `enum` é palavra reservada do Java.
Não há `core/domain`, `common`, eventos, consumidores ou abstração transacional sem uso.
Domínio, casos de uso, presenter e adaptadores internos não dependem de frameworks.
O `VehicleController` depende apenas das interfaces em `core.usecase.inputport`.
Os `Command` de cadastro pertencem a essas interfaces. As implementações ficam
diretamente em `core.usecase`, e `VehicleConfiguration` instancia as classes e
expõe os beans pelos tipos das portas de entrada. Um teste ArchUnit impede que
adaptadores internos, presenters e portas dependam das implementações.
Os resultados dos casos de uso usam entidades imutáveis; o presenter produz DTOs
internos e a camada web produz respostas HTTP próprias.

## Regras e decisões

- `vehicle_model`: UUID gerado pelo serviço, marca, modelo e ano.
  Unicidade de `(brand, model, year)`.
- `vehicle_unit`: UUID, referência obrigatória ao modelo, placa única, cor,
  preço positivo, status `AVAILABLE` e versão inicial zero.
- Cadastro de modelo e de unidade são operações independentes. O modelo deve existir.
- `LicensePlate` segue o código solicitado: remove caracteres não alfanuméricos,
  converte para maiúsculas, aceita placa tradicional ou Mercosul.
  Usa `Locale.ROOT` para normalização estável. Persiste `ABC1234`;
  apresenta também `ABC-1234` em `formattedLicensePlate`.
- `Price` usa `BigDecimal`, exige valor maior que zero e representação exata
  em `NUMERIC(19,2)`, sem arredondar valores silenciosamente.
- Status, UUID e versão são definidos pelo serviço, não são campos dos requests.
- `@Version Long` existe apenas na entidade JPA. Hibernate inicializa a versão
  e verificará conflitos em futuras atualizações. Ainda não há endpoint de alteração.
- Cada gravação é transacional pelo Spring Data (`saveAndFlush`).
  As constraints únicas resolvem a corrida entre cadastros concorrentes.
  A FK protege a referência ao modelo no banco.
- Não há idempotency key. Repetir um cadastro já existente produz HTTP 409.
- Consulta paginada: página inicial 0, tamanho padrão 20, máximo 100.
  Ordenação por UUID para resultado determinístico, não por data de cadastro.
- Sem autenticação, mensageria ou integração com serviço de vendas nesta etapa.

### Hipóteses técnicas adotadas

Estas escolhas podem ser revisadas conforme o negócio evoluir:

- Todos os campos dos requests são obrigatórios; não são cadastrados veículos sem placa.
- Marca/modelo: até 100 caracteres; cor: até 50. Espaços nas extremidades são removidos.
- Unicidade de marca/modelo/ano é sensível a maiúsculas e minúsculas:
  `Toyota` e `TOYOTA` são valores diferentes. Placas são sempre normalizadas.
- Ano de 1 a 9999, sem impor limite ligado ao ano atual ou diferenciar ano de fabricação.
- Preço tem duas casas decimais; moeda não foi definida e não há conversão monetária.
- Um modelo pode ter várias unidades, cada uma com placa distinta.
- O schema aceita somente `AVAILABLE`. Novos estados exigirão regra de domínio e
  nova migration para atualizar a constraint.
- Sem alterações/exclusões de modelos, o cadastro da unidade precisa de uma única
  gravação. Não há motivo atual para um gateway transacional adicional.
- Logs padrão do Spring Boot; requisitos de volume, SLO, métricas e rastreamento
  distribuído ainda não foram definidos.

## Comandos Make

Execute na raiz do projeto com GNU Make instalado.

| Comando | O que faz |
| --- | --- |
| `make build` | Compila, roda os testes padrão e gera o JAR em `target/`. |
| `make run` | Sobe a API localmente com Maven. Requer um PostgreSQL já em execução. |
| `make up` | Constrói a imagem da API e sobe a API e o PostgreSQL em segundo plano com Docker Compose. |

`make build` e `make run` usam Maven e JDK 21. Para conectar `make run` a um
banco com configuração diferente da padrão, exporte `DB_URL`, `DB_USERNAME`
e `DB_PASSWORD` no terminal antes de executar o comando.

## Compilar e testar sem Docker

Convenção para testes novos e existentes: separar os métodos em `//arrange`
(preparação), `//act` (execução) e `// assert` (resultados esperados).
Adicionar `//verify` quando houver verificação de interações com mocks.
Nos testes de exceção, capturar o erro em `act` e conferir seu tipo em `assert`.
Nos testes HTTP, executar a requisição em `act` e validar a resposta em `assert`.
Os testes ArchUnit avaliam as regras de dependência para proteger a arquitetura;
eles complementam os testes de comportamento e seguem a mesma organização.

Requisitos: JDK 21 e Maven. Confira ambos:

```powershell
java -version
mvn -version
mvn -B -ntp verify
```

O build padrão executa testes de domínio, casos de uso, HTTP com gateways simulados
e arquitetura. Não inicia PostgreSQL nem Docker. Gera o JAR em `target/`.

Se `java -version` apontar para Java 8 e o Maven para Java 21, confira a ordem do
`PATH`. Nesta sessão, `Oracle\Java\java8path` teve prioridade sobre o JDK 21,
apesar de `JAVA_HOME` apontar para o JDK correto. Para a sessão PowerShell atual:

```powershell
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
```

## Executar com Docker Compose

Na raiz do projeto, suba a API e o PostgreSQL 17 Alpine:

```powershell
docker compose up --build -d
docker compose logs -f app
```

A API fica em `http://localhost:8080` após o Spring Boot concluir a inicialização.
O Compose aguarda o PostgreSQL aceitar conexões antes de iniciar a API.
O volume `vehicle_inventory_data` persiste os dados ao executar `docker compose down`.

Se já houver dados em um volume criado com a imagem anterior (`postgres:17`),
defina `POSTGRES_IMAGE=postgres:17` no `.env` antes de reutilizar esse volume.
Para migrar esses dados para Alpine, exporte com `pg_dump` na imagem anterior
e restaure em um volume inicializado pela imagem Alpine.

## Executar a aplicação com Maven

É necessário um PostgreSQL acessível. Para subir somente o banco pelo Compose:

```powershell
docker compose up -d --wait postgres
mvn spring-boot:run
```

Os valores padrão são exclusivamente para desenvolvimento local. Para outro banco,
configure as variáveis de ambiente antes de iniciar:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/vehicle_inventory"
$env:DB_USERNAME = "vehicle_inventory"
$env:DB_PASSWORD = "local_inventory_password"
mvn spring-boot:run
```

`SERVER_PORT` permite mudar a porta publicada da API pelo Compose ou a porta
da aplicação quando executada diretamente com Maven.
`.env.example` documenta variáveis do Compose; copiar para `.env` é opcional.
Spring Boot não carrega `.env` automaticamente: exporte as variáveis no terminal.
`DB_PORT` altera a porta publicada pelo Compose; ajuste `DB_URL` de acordo.

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

O Liquibase aplica as migrations no startup. Hibernate usa `ddl-auto: validate`,
validando o schema sem criá-lo ou alterá-lo.

## Rotas e exemplos

| Método | Rota | Resultado |
| --- | --- | --- |
| POST | /api/v1/vehicle-models | Cadastra modelo (201 + Location) |
| GET | /api/v1/vehicle-models/{id} | Consulta modelo |
| GET | /api/v1/vehicle-models?page=0&size=20 | Lista modelos |
| POST | /api/v1/vehicle-units | Cadastra unidade (201 + Location) |
| GET | /api/v1/vehicle-units/{id} | Consulta unidade |
| GET | /api/v1/vehicle-units?page=0&size=20 | Lista unidades |

A listagem de unidades aceita filtros opcionais `modelId` e `licensePlate`,
combinados por AND. A placa do filtro também é normalizada.

Exemplo PowerShell:

```powershell
$model = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/vehicle-models" -ContentType "application/json" -Body '{"brand":"Toyota","model":"Corolla","year":2025}'

$body = @{
    modelId = $model.id
    licensePlate = "ABC-1234"
    color = "Prata"
    price = 125000.00
} | ConvertTo-Json

$unit = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/v1/vehicle-units" -ContentType "application/json" -Body $body

Invoke-RestMethod "http://localhost:8080/api/v1/vehicle-units/$($unit.id)"
Invoke-RestMethod "http://localhost:8080/api/v1/vehicle-units?licensePlate=ABC1234"
```

Listagens retornam `items`, `page`, `size`, `totalElements` e `totalPages`.
Erros usam `ProblemDetail`: 400 para entrada inválida, 404 para recurso ausente
e 409 para conflito de integridade ou versão. Erros de validação incluem `errors`
por campo. Detalhes SQL não são expostos.

## Migrations Liquibase

Os DDLs ficam em SQL formatado do Liquibase; o YAML apenas declara a ordem dos includes.
A sequência de seis dígitos é uma convenção deste projeto, não uma exigência do Liquibase.

Cada arquivo contém `--liquibase formatted sql`, um changeset como
`--changeset vehicle-inventory:000001` e rollback explícito.
A identidade de um changeset usa ID, autor e caminho do arquivo.

Para evoluir, adicione `000003_descricao.sql` e um include no master.
Não renomeie nem edite migrations já aplicadas; crie novas.
Os rollbacks iniciais removem tabelas e dados e não são executados automaticamente.

## Testes de integração — segunda etapa

Com Docker disponível:

```powershell
mvn -B -ntp -Pintegration verify
```

O Testcontainers cria um PostgreSQL 17 isolado e descartável, sem usar o banco do
Compose. O perfil valida migrations, constraints, cadastro/consulta completos,
duplicidade de placa normalizada e modelo, paginação, optimistic locking e Swagger UI.
Sem Docker, esse perfil falha explicitamente; não pula os testes silenciosamente.

Na entrega inicial, os testes com PostgreSQL/Docker não foram executados, conforme
a decisão de deixá-los para a segunda etapa. Portanto, a validação de startup com
banco real e de optimistic locking em PostgreSQL permanece pendente.
