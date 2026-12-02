# Clínica MVP — Agendamento e Prontuário

Sistema desktop em **Java 21 (LTS) + JavaFX 21 + MySQL 8**, baseado nos requisitos funcionais e no modelo EER enviados.

## Requisitos
- JDK 21 (ex.: Temurin 21) e Maven 3.9+
- MySQL 8 em execução
- VS Code com *Extension Pack for Java* (ou Antigravity)

## Como rodar
1. Ajuste usuário/senha do MySQL em `src/main/resources/application.properties`
   (padrão: `root` / `root`). O banco `clinica`, as tabelas e os dados iniciais são criados automaticamente.
   (Alternativa: `database/schema.sql` para criar manualmente.)
2. No terminal da pasta do projeto: `mvn javafx:run` (ou `executar.sh` / `executar.bat`).
   No VS Code também funciona o botão Run em `Launcher.java`.
3. Gerar JAR único: `mvn package` → `java -jar target/clinica-mvp-1.0.0-all.jar`

## Primeiro acesso
Recepcionista inicial: **CPF 529.982.247-25 · senha `admin123`** (troque a senha após entrar).
Fluxo sugerido: cadastrar médico (recepção) → médico entra e usa *Atualizar agenda* → cadastrar paciente → *Nova consulta* → médico abre *Acessar consulta* (prontuário).

## Perfis
| Recurso | Recepcionista | Médico |
|---|---|---|
| Cadastro/edição/inativação de pacientes, médicos e recepcionistas | ✔ | — |
| Nova, editar e cancelar consulta | ✔ | — |
| Atualizar agenda | — | ✔ |
| Acessar consulta (prontuário, receita, exames, finalizar) | — | ✔ |
| Histórico de consultas e de usuários | ✔ | ✔ |

## Responsividade
Layout fluido: menu lateral em janelas largas e menu ☰ em janelas estreitas, formulários que quebram em colunas conforme a largura, tabelas e áreas com rolagem. Janela mínima 380×560.

## Estrutura
`dao/` acesso ao MySQL · `model/` entidades · `ui/` telas JavaFX · `util/` validações, senha (PBKDF2), config.

## Observações
- Consultas duram 30 min (`Config.DURACAO_CONSULTA_MIN`).
- CPF e CRM não podem ser alterados após o cadastro (são chaves).
- A assinatura eletrônica é um hash SHA-256 do conteúdo + identificação do médico (não é ICP-Brasil).
