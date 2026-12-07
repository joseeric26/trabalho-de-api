# Trabalho API

API REST de usuários feita com Java 21, Spring Boot 3.5.7, Spring Data JPA, Maven e PostgreSQL. O projeto reúne validação de dados, tratamento de erros, paginação, autenticação JWT, controle de acesso por perfil e documentação OpenAPI.

- [API publicada no Render](https://trabalho-api-olt4.onrender.com/usuarios?page=1&limit=2)
- [Swagger UI público](https://trabalho-api-olt4.onrender.com/api-docs)
- [Repositório no GitHub](https://github.com/joseeric26/trabalho-de-api)
- [Coleção do Postman](docs/Trabalho%20API.postman_collection.json)
- [Evidências dos testes](docs/)

## Como executar localmente

1. Instale Java 21, Maven e PostgreSQL.
2. Crie um banco de desenvolvimento chamado `trabalho`. Execute `api/criar_usuarios.sql` e depois `api/adicionar_autenticacao_usuarios.sql` nesse banco.
3. Na raiz do repositório, abra o PowerShell e configure a conexão e a chave de assinatura.

   ```powershell
   Set-Location .\api

   $env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/trabalho'
   $env:SPRING_DATASOURCE_USERNAME = 'postgres'
   $senhaBanco = Read-Host 'Digite a senha do PostgreSQL' -AsSecureString
   $env:SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', $senhaBanco).Password

   $bytesJwt = New-Object byte[] 32
   $geradorJwt = [System.Security.Cryptography.RandomNumberGenerator]::Create()
   $geradorJwt.GetBytes($bytesJwt)
   $geradorJwt.Dispose()
   $env:JWT_SECRET = [Convert]::ToBase64String($bytesJwt)

   mvn spring-boot:run
   ```

4. Abra o [Swagger UI local](http://localhost:8080/api-docs). Para reiniciar na mesma sessão, pressione **Ctrl + C** e execute `mvn spring-boot:run` novamente. Em outra sessão, configure as variáveis de ambiente antes de iniciar.

Com o banco disponível e as mesmas variáveis configuradas, `mvn package` executa o teste de inicialização do Spring e gera o JAR em `api/target`. A configuração `server.port=${PORT:8080}` usa a porta indicada pela plataforma de hospedagem e adota `8080` no ambiente local.

## Atividade 1 — Validação de dados e tratamento global de erros

`POST /usuarios` recebe `nome` e `email`. A API verifica os campos obrigatórios e o formato do e-mail antes de gravar. Um cadastro válido retorna `201 Created`. A restrição `uk_usuarios_email` garante a unicidade no PostgreSQL. Quando o e-mail já existe, a API retorna `409 Conflict` com `EMAIL_ALREADY_EXISTS`.

O tratamento global gera respostas com `status`, `error`, `message`, `details` e `timestamp`. A estrutura é reutilizada em erros de entrada, autenticação, autorização e falhas inesperadas.

| Situação | HTTP | Código no JSON |
|---|---:|---|
| Campo inválido | 400 | `VALIDATION_ERROR` |
| Corpo JSON malformado | 400 | `INVALID_JSON` |
| Credenciais ou token inválidos | 401 | `REQUEST_ERROR` |
| Perfil sem permissão | 403 | `REQUEST_ERROR` |
| Caminho sem rota correspondente | 404 | `NOT_FOUND` |
| Usuário inexistente em operação administrativa | 404 | `REQUEST_ERROR` |
| E-mail já cadastrado | 409 | `EMAIL_ALREADY_EXISTS` |
| Falha inesperada | 500 | `INTERNAL_ERROR` |

Em erros de validação, `details` indica o campo e o motivo. Em falhas internas, o servidor registra a exceção e devolve uma mensagem genérica ao cliente.

**Reflexão.** Um *stack trace* pode revelar caminhos de arquivos, classes, bibliotecas e detalhes do banco. Esses dados ficam no log do servidor, onde ajudam a equipe a investigar. Um formato estável permite que o frontend identifique conflitos pelo código e associe mensagens de validação aos campos correspondentes.

## Atividade 2 — Paginação, ordenação e filtros

`GET /usuarios` retorna uma página de registros em `data` e os metadados em `meta`.

| Parâmetro | Comportamento |
|---|---|
| `page` | Número da página. Começa em `1` |
| `limit` | Itens por página. Padrão `10`, máximo `100` |
| `sort` | Campo de ordenação. Aceita `id`, `nome` e `email` |
| `order` | Direção da ordenação. Aceita `asc` e `desc` |
| `nome`, `email` | Filtros parciais combináveis, sem distinção de maiúsculas e minúsculas |
| `minId`, `maxId` | Limites inclusivos do intervalo de IDs |

A ordenação padrão é por `id` crescente. O `id` também serve de desempate. A API rejeita parâmetros inválidos com `400`. Os totais refletem os filtros aplicados. Uma consulta válida sem registros devolve `200 OK` com `data: []`.

Exemplo de consulta:

```text
GET /usuarios?page=1&limit=5&nome=Ana&minId=1&maxId=20&sort=nome&order=asc
```

`meta` contém `totalItems`, `itemsPerPage`, `currentPage`, `totalPages`, `first`, `prev`, `next` e `last`. Os links de navegação preservam os filtros e a ordenação. Quando um link não se aplica, seu valor é `null`.

**Reflexão.** Retornar todos os registros de uma vez aumenta o trabalho do banco, o consumo de memória e o volume transferido pela rede. A paginação limita o volume de cada resposta. Com metadados e links previsíveis, o frontend pode reutilizar a navegação e calcular quando habilitar os botões de página anterior e próxima.

## Atividade 3 — Autenticação, perfis e OpenAPI

`POST /register` valida os dados, gera o hash da senha com **BCrypt** e atribui o perfil `cliente`. A senha e o hash ficam fora do JSON de resposta. `POST /login` verifica as credenciais e retorna um JWT assinado com o ID do usuário em `sub`, o perfil e a expiração. O token tem validade de uma hora.

A API lê `Authorization: Bearer <token>` e verifica a assinatura e a expiração antes de atender às rotas protegidas. Os perfis `cliente`, `tecnico` e `admin` podem consultar o próprio perfil com token válido. Atualização e exclusão exigem `admin`. Para testar pelo Swagger, faça login, copie o valor de `token` e use o botão **Authorize**.

### Rotas e permissões

| Método e rota | Acesso | Entrada | Resposta de sucesso |
|---|---|---|---|
| `POST /usuarios` | Público | `nome`, `email` | `201` com os dados do cadastro |
| `GET /usuarios` | Público | Parâmetros de paginação, ordenação e filtros | `200` com `data` e `meta` |
| `POST /register` | Público | `nome`, `email`, `senha` | `201` com `nome` e `email` |
| `POST /login` | Público | `email`, `senha` | `200` com `token` e `tipo` |
| `GET /perfil` | Token válido | Cabeçalho `Authorization` | `200` com `id` e `perfil` |
| `PUT /usuarios/{id}` | `admin` | ID na URL e `nome`, `email` no JSON | `204` com corpo vazio |
| `DELETE /usuarios/{id}` | `admin` | ID na URL | `204` com corpo vazio |

### Modelo do banco de dados

| Campo de `usuarios` | Tipo ou formato | Regra |
|---|---|---|
| `id` | Inteiro de 64 bits | Chave primária gerada pelo banco |
| `nome` | `TEXT` | Obrigatório |
| `email` | `TEXT` | Obrigatório e único por `uk_usuarios_email` |
| `senha_hash` | `TEXT` | Guarda o hash BCrypt. Cadastros legados podem ter valor nulo |
| `perfil` | `TEXT` | Obrigatório, com padrão `cliente`. Aceita `cliente`, `tecnico` e `admin` |

O script `criar_usuarios.sql` cria a tabela base. A migração `adicionar_autenticacao_usuarios.sql` acrescenta `senha_hash` e `perfil`, preservando os cadastros anteriores. Contas sem hash não fazem login por senha. O registro público atribui `cliente`, e os perfis privilegiados são administrados diretamente no banco.

### Diagrama de casos de uso

```mermaid
flowchart LR
    V["Visitante"]
    U["Usuário autenticado<br/>cliente, tecnico ou admin"]
    A["Administrador"]

    V --> C(["Cadastrar usuário"])
    V --> L(["Listar usuários"])
    V --> E(["Entrar na API"])
    U --> P(["Consultar o próprio perfil"])
    A --> P
    A --> T(["Atualizar cadastro"])
    A --> X(["Excluir cadastro"])
```

### Diagrama de classes

```mermaid
classDiagram
    class Usuario {
        id
        nome
        email
        senhaHash
        perfil
        atualizarCadastro(nome, email)
    }
    class UsuarioController
    class UsuarioRepository
    class UsuarioDto
    class PaginaUsuariosDto
    class JwtService {
        gerarToken(usuario)
        validarToken(token)
    }
    class AutenticacaoInterceptor
    class AdminInterceptor
    class WebConfig

    UsuarioController --> UsuarioRepository
    UsuarioController --> JwtService
    UsuarioController --> UsuarioDto
    UsuarioController --> PaginaUsuariosDto
    UsuarioRepository --> Usuario
    JwtService --> Usuario
    AutenticacaoInterceptor --> JwtService
    WebConfig --> AutenticacaoInterceptor
    WebConfig --> AdminInterceptor
```

### Diagrama de atividades

```mermaid
flowchart TD
    A([Início]) --> B["Enviar e-mail e senha ao POST /login"]
    B --> C{"Credenciais válidas?"}
    C -- Não --> D["Retornar 401"]
    C -- Sim --> E["Emitir JWT com ID, perfil e expiração"]
    E --> F["Enviar requisição à rota protegida com Bearer Token"]
    F --> G{"Token válido e vigente?"}
    G -- Não --> D
    G -- Sim --> H{"A rota exige admin?"}
    H -- Não --> I["Executar a rota"]
    H -- Sim --> J{"O perfil é admin?"}
    J -- Sim --> I
    J -- Não --> K["Retornar 403"]
    D --> Z([Fim])
    I --> Z
    K --> Z
```

**Reflexão.** Senhas em texto plano ficam imediatamente disponíveis a quem obtiver acesso ao banco. Com criptografia reversível, o acesso à chave permite recuperar as senhas. O BCrypt usa um *salt* individual e torna cada tentativa de adivinhar uma senha mais custosa. O OpenAPI documenta entradas, respostas e exigências de autenticação. Isso reduz erros de integração e permite demonstrar o login e as rotas protegidas pelo Swagger.

## Atividade 4 — Integração, testes e deploy

O CRUD reúne cadastro, listagem, atualização e exclusão. A atualização altera o nome e o e-mail, aplica a mesma validação de entrada e retorna `409` em caso de e-mail duplicado. Atualização e exclusão exigem o perfil `admin`.

O Render constrói a imagem a partir de `api/Dockerfile`. A aplicação usa PostgreSQL na nuvem e disponibiliza o Swagger por HTTPS. As credenciais do banco e a chave `JWT_SECRET` são configuradas por variáveis de ambiente.

### Como reproduzir os testes

Importe a [coleção Trabalho API](docs/Trabalho%20API.postman_collection.json). Use `baseUrl` com `http://localhost:8080` para testar localmente ou com `https://trabalho-api-olt4.onrender.com` para testar no Render.

Execute primeiro o cadastro, depois o login do cliente e então a consulta de perfil. O cadastro gera dados de teste, e o login guarda o JWT em `tokenCliente`. Para o cenário administrativo de recurso inexistente, faça login com uma conta de teste que já tenha perfil `admin` e preencha localmente `tokenAdmin` com o JWT recebido.

| Cenário | Resultado esperado |
|---|---|
| Registrar cliente | `201 Created` |
| Fazer login com credenciais válidas | `200 OK` com JWT |
| Consultar perfil com token válido | `200 OK` com ID e perfil |
| Enviar um e-mail inválido no cadastro | `400 Bad Request` |
| Consultar perfil sem token | `401 Unauthorized` |
| Tentar excluir com token de cliente | `403 Forbidden` |
| Tentar excluir como admin com ID inexistente | `404 Not Found` |
| Atualizar para um e-mail já cadastrado | `409 Conflict` |

As capturas dos principais fluxos estão em [`docs`](docs/).

### Roteiro da apresentação de 10 minutos

| Tempo | Demonstração |
|---|---|
| 0–2 min | Mostrar a API publicada e explicar o caminho da requisição entre controller, repositório e PostgreSQL |
| 2–4 min | Mostrar a listagem no Swagger com paginação, ordenação e filtros |
| 4–7 min | Cadastrar uma conta de teste, fazer login e consultar `/perfil` com **Authorize** |
| 7–9 min | Demonstrar `400` com entrada inválida, `401` sem token e `403` com perfil sem permissão |
| 9–10 min | Mostrar a coleção do Postman, as evidências e o repositório |

**Reflexão.** Na máquina local, a aplicação roda com uma configuração conhecida, perto do banco e normalmente com poucos acessos simultâneos. Em um deploy, ela precisa lidar com configuração externa, rede, credenciais, HTTPS e concorrência. O Swagger torna o contrato visível, a coleção permite repetir os testes e o deploy permite que outra pessoa execute os mesmos fluxos em um ambiente separado.