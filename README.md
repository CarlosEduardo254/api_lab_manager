# Lab Manager API

API REST em Java e Spring Boot para gerenciar laboratórios acadêmicos. Ela cadastra usuários (professores e alunos) e laboratórios, controla reservas de laboratório, registra a frequência de alunos e organiza produções acadêmicas (artigos, apostilas e atas) e publicações em redes sociais.

## Tecnologias

- Java 21
- Spring Boot 3.3.2 (Spring Web, Spring Data JPA e Bean Validation)
- MySQL
- Lombok
- Maven (com Maven Wrapper)

## Entidades

| Entidade | Classe | Campos principais |
|---|---|---|
| Usuário | `Usuario` | nome, tipo (`PROFESSOR` ou `ALUNO`), e-mail |
| Laboratório | `Laboratorio` | nome, capacidade, status (`RESERVADO` ou `NAO_RESERVADO`) |
| Reserva | `Usuario_reserva_lab` | datas e horários de início e fim, motivo, turma/frequência, solicitante, laboratório |
| Frequência | `Frequencia` | data, hora, aluno, presença, professor responsável |
| Produção | `Producao` | tipo (`ARTIGO`, `APOSTILA` ou `ATA`), título, descrição, data, autor |
| Publicação | `Publicacao` | rede social (`FACEBOOK`, `X`, `INSTAGRAM` ou `YOUTUBE`), descrição, data, autor |

```mermaid
erDiagram
    USUARIO ||--o{ RESERVA : solicita
    LABORATORIO ||--o{ RESERVA : recebe
    USUARIO ||--o{ FREQUENCIA : registra
    USUARIO ||--o{ PRODUCAO : cria
    USUARIO ||--o{ PUBLICACAO : cria
```

Excluir um usuário remove também os registros ligados a ele. Excluir um laboratório remove as reservas dele.

## Como rodar

### Pré-requisitos

- JDK 21
- MySQL em execução

Não é preciso instalar o Maven: o wrapper (`mvnw`) baixa a versão certa na primeira execução.

### 1. Clone o repositório e crie o banco

Depois de clonar, crie o banco `pi` no MySQL:

```sql
CREATE DATABASE pi;
```

### 2. Configure as variáveis de ambiente

| Variável | Obrigatória | Padrão |
|---|---|---|
| `DB_PASSWORD` | sim | nenhum |
| `DB_URL` | não | `jdbc:mysql://localhost:3306/pi` |
| `DB_USERNAME` | não | `root` |

O projeto não traz scripts SQL nem cria as tabelas sozinho. Na primeira execução, defina também `SPRING_JPA_HIBERNATE_DDL_AUTO=update` para o Hibernate criá-las.

PowerShell:

```powershell
$env:DB_PASSWORD = "sua_senha"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "update"
```

Linux ou macOS:

```bash
export DB_PASSWORD="sua_senha"
export SPRING_JPA_HIBERNATE_DDL_AUTO=update
```

### 3. Inicie a aplicação

PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux, macOS ou Git Bash:

```bash
./mvnw spring-boot:run
```

A API fica disponível em `http://localhost:8080`.

### Banco criado por uma versão anterior

Versões anteriores permitiam só uma reserva por usuário, com uma restrição única que o `ddl-auto=update` não remove. Se o seu banco foi criado assim, descubra o nome do índice (coluna `Key_name`):

```sql
USE pi;
SHOW INDEX FROM usuario_reserva_lab WHERE Column_name = 'id_solicitante' AND Non_unique = 0;
```

Depois troque-o por um índice comum, colocando o nome encontrado no lugar de `NOME_DO_INDICE`. Nenhum dado é apagado:

```sql
ALTER TABLE usuario_reserva_lab
  ADD INDEX idx_reserva_solicitante (id_solicitante),
  DROP INDEX NOME_DO_INDICE;
```

Se a primeira consulta não retornar nada, não há o que fazer.

## Endpoints

Os corpos são JSON. Datas usam o formato `yyyy-MM-dd` e horários `HH:mm`. Nas atualizações (`PUT`), o `id` do registro vai no corpo, não na URL.

### Login

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/auth/login` | Confere `nome` e `email`. Responde 200, ou 401 se não encontrar o usuário. |

É apenas uma conferência de dados: não há senha nem token, e os demais endpoints são abertos.

### Usuários

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/usuario` | Cadastra um usuário |
| `GET` | `/usuario` | Lista todos |
| `GET` | `/usuario/{id}` | Busca por id |
| `PUT` | `/usuario` | Atualiza os campos enviados |
| `DELETE` | `/usuario/{id}` | Exclui |

```json
{ "nome": "Ana", "tipo_usuario": "PROFESSOR", "email": "ana@exemplo.com" }
```

### Laboratórios

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/laboratorio` | Cadastra um laboratório |
| `GET` | `/laboratorio` | Lista todos |
| `GET` | `/laboratorio/{id}` | Busca por id |
| `PUT` | `/laboratorio` | Atualiza `nome_lab` e `capacidade` |
| `DELETE` | `/laboratorio/{id}` | Exclui |

```json
{ "nome_lab": "Lab de Redes", "capacidade": 30 }
```

### Reservas

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/reserva-lab` | Cria uma reserva |
| `GET` | `/reserva-lab` | Lista todas |
| `GET` | `/reserva-lab/{id}` | Busca por id |
| `GET` | `/reserva-lab/reservas-laboratorio?id_lab={id}` | Reservas de um laboratório (404 se não houver) |
| `GET` | `/reserva-lab/reservas-usuario?id_usuario={id}` | Reservas de um usuário (404 se não houver) |
| `PUT` | `/reserva-lab` | Atualiza os campos enviados |
| `DELETE` | `/reserva-lab/{id}` | Exclui |

```json
{
  "id_lab_reservado": 1,
  "id_solicitante": 1,
  "data_inicio": "2030-03-10",
  "data_fim": "2030-03-10",
  "hora_inicio": "14:00",
  "hora_fim": "16:00",
  "lab_frequencia": "Turma A",
  "motivo_reserva": "Aula prática"
}
```

Regras aplicadas:

- as datas não podem estar no passado;
- a data final não pode ser anterior à inicial, e a hora final não pode ser anterior à inicial;
- reserva para o mesmo dia exige pelo menos 1 hora de antecedência;
- na criação, não pode haver outra reserva do mesmo laboratório em data e horário sobrepostos.

No `PUT`, envie o `id` e só os campos que quer mudar; as regras de data e hora valem para o período resultante. O solicitante e a data em que a reserva foi feita não mudam.

Uma regra violada ou um horário já ocupado responde 400, com a explicação no corpo.

### Frequências

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/frequencia` | Registra uma frequência |
| `GET` | `/frequencia/{id}` | Busca por id |
| `GET` | `/frequencia/frequenciasProfessor?idProfessor={id}` | Frequências de um professor |
| `PUT` | `/frequencia` | Atualiza os campos enviados |
| `DELETE` | `/frequencia/{id}` | Exclui |

```json
{ "data": "2030-03-10", "hora": "14:00", "lab_frequencia": "Bia", "tipo_de_usua": "Presente", "id_usuario_prof": 1 }
```

Nesta rota, `lab_frequencia` recebe o nome do aluno e `tipo_de_usua` a presença (`Presente` ou `Faltou`).

### Produções

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/producao` | Cadastra uma produção |
| `GET` | `/producao/{id}` | Busca por id |
| `GET` | `/producao/producoesUsuario?id_usuario={id}` | Produções de um usuário |
| `PUT` | `/producao` | Atualiza os campos enviados (id em `id_producao`) |
| `DELETE` | `/producao/{id}` | Exclui |

```json
{ "tipo_conteudo": "ARTIGO", "titulo": "Redes definidas por software", "descricao": "Resumo do artigo", "data_publicacao": "2030-03-10", "id_usuario_criador": 1 }
```

### Publicações

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/publicacao` | Cadastra uma publicação |
| `GET` | `/publicacao/{id}` | Busca por id |
| `GET` | `/publicacao/publicacoesUsuario?id_usuario={id}` | Publicações de um usuário |
| `PUT` | `/publicacao` | Atualiza os campos enviados (id em `id_publi`) |
| `DELETE` | `/publicacao/{id}` | Exclui |

```json
{ "rede_social": "INSTAGRAM", "descricao": "Divulgação do evento", "data_publi": "2030-03-10", "id_usuario_criador": 1 }
```

## Limitações conhecidas

- `PUT /reserva-lab` não verifica conflito de horário com outras reservas.
- Um `POST` sem um campo obrigatório responde 500 em vez de 400.
- Um `POST` em `/usuario` ou `/laboratorio` com o `id` de um registro existente sobrescreve esse registro.
- O status do laboratório só é calculado quando a reserva é criada, e uma reserva que começa no próprio dia não o marca como `RESERVADO`.

## Testes

```bash
./mvnw test
```

Hoje há apenas o teste de carga do contexto do Spring, que precisa do MySQL configurado.
