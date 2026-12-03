# Sistema Integrado de Gestão de Atendimento em uma Clínica

> **Instituto Federal de Sergipe (IFS)**  
> **Curso:** Bacharelado em Sistemas de Informação  
> **Disciplina:** Algoritmos e Estruturas de Dados I  
> **Professor:** José Solenir Lima Figuerêdo  
> **Projeto:** Grupo 1  
> **Integrantes:** Gabriel Santos *(adicionar os demais integrantes do Grupo 1)*

---

## 1. Objetivo

Desenvolver uma aplicação Java em modo console, com dados mantidos em memória, para gerenciar todo o fluxo operacional de uma clínica multiprofissional: cadastro de pacientes e profissionais, agendamento de consultas, registro de chegada (check-in), triagem por prioridade, controle de filas por especialidade, chamada e encerramento de atendimentos, histórico cronológico, operações reversíveis com desfazer (*undo*) e emissão de relatórios e indicadores.

---

## 2. Módulos e Funcionalidades (RF01–RF28)

O sistema contempla os 28 requisitos funcionais previstos na especificação, organizados em seis módulos:

1. **Cadastros Base (`RF01–RF07`)**: cadastro, edição, consulta por código/nome, navegação bidirecional e inativação lógica de pacientes (preservando histórico); cadastro de especialidades e profissionais com disponibilidade.
2. **Agenda de Consultas (`RF08–RF12`)**: agendamento com bloqueio de conflito de horário por profissional, consulta por filtros, remarcação validada e cancelamento com registro de motivo.
3. **Recepção, Triagem e Filas (`RF13–RF17`)**: registro de chegada (agendada ou não agendada), classificação de prioridade sem diagnóstico clínico, inserção em fila por especialidade, política de atendimento anti-inanição (*starvation*) e visualização da fila.
4. **Atendimento e Histórico (`RF18–RF22`)**: chamada do próximo paciente, tratamento de ausência, finalização com observação administrativa, consulta de histórico cronológico do paciente e busca por período, profissional ou especialidade.
5. **Auditoria e Desfazer (`RF23–RF24`)**: registro de operações administrativas em pilha e funcionalidade de desfazer para operações reversíveis com confirmação prévia.
6. **Relatórios, Indicadores e Menu (`RF25–RF28`)**: relatórios de consultas e ausências por período, indicadores operacionais (incluindo tempo médio de espera estimado), exportação textual/CSV opcional e menu interativo de console.

---

## 3. Estruturas de Dados e Análise Assintótica (Big-O)

As estruturas obrigatórias serão encapsuladas no pacote `structures`, utilizando as implementações padrão do JDK com contratos restritos às invariantes de cada estrutura:

| Estrutura | Implementação base (JDK) | Papel no sistema | Operações principais e Complexidade (Big-O) |
| :--- | :--- | :--- | :--- |
| **Lista Duplamente Encadeada** | `java.util.LinkedList<T>` | Armazenamento do cadastro de pacientes, permitindo inserção, busca, atualização, inativação lógica e percurso bidirecional (`primeiro ↔ último`). | Inserção no início/fim: `O(1)` · Busca por código/nome: `O(n)` · Navegação para próximo/anterior com iterador: `O(1)` |
| **Fila (FIFO)** | `java.util.ArrayDeque<T>` (`Queue<T>`) | Gerenciamento de pacientes aguardando atendimento por especialidade (três filas FIFO por prioridade + política anti-*starvation*). | Enfileirar (`offer`): `O(1)` amortizado · Desenfileirar (`poll`): `O(1)` · Consultar frente (`peek`): `O(1)` · Exibição: `O(n)` |
| **Pilha (LIFO)** | `java.util.ArrayDeque<T>` (`Deque<T>`) | Histórico de operações administrativas e execução do *desfazer* (*undo*) para operações reversíveis. | Empilhar (`push`): `O(1)` amortizado · Desempilhar (`pop`): `O(1)` · Consultar topo (`peek`): `O(1)` |

---

## 4. Versão do JDK e Requisitos Técnicos

- **Versão do JDK utilizada:** Java **21** (Eclipse Temurin 21, compatível com JDK 21 ou superior).
- **Interface:** Aplicação de console (UTF-8), sem dependência de banco de dados externo ou bibliotecas de terceiros.
- **Privacidade:** Todos os dados são fictícios e mantidos exclusivamente em memória durante a execução.

---

## 5. Organização dos Pacotes

```text
sistema-gestao-clinica/
├── .gitignore
├── README.md
└── src/
    ├── main/          # Ponto de entrada da aplicação (Main.java)
    ├── model/         # Entidades de domínio e enumerações (Paciente, Profissional, Agendamento, Atendimento, etc.)
    ├── structures/    # Encapsulamento das 3 estruturas de dados (Lista, Fila, Pilha) e documentação Big-O
    ├── service/       # Regras de negócio, validações, escalonamento de filas, undo e relatórios
    ├── exception/     # Exceções específicas de domínio e regras de negócio
    ├── ui/            # Menus de console e leitura validada de entradas do usuário
    └── util/          # Dados de demonstração (seed), relógio simulado e utilitários
```

---

## 6. Como Compilar e Executar

A partir da raiz do projeto:

### Windows (PowerShell)

```powershell
# Compilar o projeto atual
javac -encoding UTF-8 -d out src\main\Main.java

# Executar a aplicação
java -cp out main.Main
```

*(Quando novos pacotes e classes `.java` forem adicionados, compile todos os fontes com:)*

```powershell
$arquivos = Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out $arquivos
java -cp out main.Main
```

### Linux / macOS (Bash)

```bash
# Compilar todos os fontes
javac -encoding UTF-8 -d out $(find src -name "*.java")

# Executar a aplicação
java -cp out main.Main
```

---

## 7. Fluxo de Trabalho com Git e GitHub

- **`main` sempre estável:** nenhum código que não compile deve ser enviado diretamente para `main`.
- **Branches por funcionalidade:** criar branches curtas e descritivas (ex.: `feat/estruturas-dados`, `feat/modelos-dominio`, `feat/servico-agenda`).
- **Commits semânticos:** seguir o padrão Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`).
- **Pull Requests:** revisar alterações via PR antes de integrar na `main`, garantindo que todos os integrantes dominem o código.

---

## 8. Dados de Demonstração e Limitações Conhecidas

- **Dados de demonstração:** serão adicionados no pacote `util` nas próximas etapas para permitir testar os cenários obrigatórios imediatamente ao iniciar o sistema.
- **Limitações conhecidas:**
  - Persistência apenas em memória (ao encerrar o programa, os registros são descartados, conforme escopo do projeto).
  - Nesta etapa inicial, apenas a arquitetura de pacotes, documentação base e ponto de entrada (`Main`) estão implementados; os módulos funcionais serão construídos de forma incremental.
