# Sistema Integrado de Gestão de Atendimento em uma Clínica

Projeto da disciplina **Algoritmos e Estruturas de Dados I** (Instituto Federal de Sergipe — Bacharelado em Sistemas de Informação, Grupo 1).

## 1. Objetivo

Gerenciar em memória, via aplicação Java de console, o fluxo operacional completo de uma clínica multiprofissional: cadastros, agendamentos, triagem administrativa, filas de espera por especialidade com controle de prioridades, chamadas, ausências, encerramento de atendimentos, histórico com mecanismo de desfazer, relatórios gerenciais e autenticação simplificada por perfis.

## 2. Versão do JDK

* **JDK:** Java 21+ (testado com JDK 21 e JDK 25)
* Sem dependências ou frameworks externos.

## 3. Funcionalidades Implementadas

* **Cadastros (RF01–RF07):** pacientes (com código único, alteração, busca, navegação bidirecional e inativação lógica sem apagar histórico), especialidades e profissionais com disponibilidade.
* **Agendamentos (RF08–RF12):** marcação de consultas, bloqueio de conflito de horário para o mesmo profissional, consulta por filtros, remarcação e cancelamento com motivo.
* **Atendimento e Filas (RF13–RF22):** check-in (agendado ou não), triagem por prioridade (`ALTA`, `MEDIA`, `BAIXA`), fila por especialidade com política anti-inanição, exibição de posição na fila, chamada, registro de ausências (retorno na 1ª, encerramento na 2ª), finalização com observação administrativa, histórico cronológico (inclusive de pacientes inativos) e busca filtrada.
* **Histórico e Desfazer (RF23–RF24):** pilha de operações com confirmação antes de desfazer alterações cadastrais, inativações, agendamentos, remarcações e cancelamentos; finalizações de atendimento são bloqueadas contra reversão.
* **Relatórios, Indicadores e Menu (RF25–RF28):** relatório por período (agendadas, realizadas, canceladas e ausentes), indicadores gerais (totais, fila e tempo médio de espera), exportação em CSV e menu de console integrado.
* **Extensões Opcionais (Seção 12):**
  * **Exportação CSV** de relatórios por período (RF27).
  * **Autenticação simplificada por perfis (`RECEPCAO` e `COORDENACAO`)** utilizando tabela hash (`HashMap`) e hash `SHA-256` para credenciais, restringindo relatórios/indicadores/CSV à coordenação.

## 4. Organização dos Pacotes

```text
src/
├── enums/       # Prioridade, StatusAgendamento, StatusAtendimento, TipoOperacao, PerfilAcesso
├── exception/   # RegraNegocioException, EntidadeNaoEncontradaException
├── main/        # Main (seed inicial, autenticação e menu principal)
├── model/       # Paciente, Especialidade, Profissional, Agendamento, Atendimento, OperacaoHistorico, Usuario
├── service/     # PacienteService, EspecialidadeService, ProfissionalService, AgendamentoService,
│                # AtendimentoService, HistoricoService, RelatorioService, AutenticacaoService
├── structures/  # ListaDuplamenteEncadeada, Fila, Pilha
├── test/        # 10 suítes de testes unitários e de integração em Java puro
├── ui/          # MenuPaciente, MenuProfissional, MenuEspecialidade, MenuAgendamento, MenuAtendimentoConsole
└── util/        # RelogioSimulado, GeradorCodigo, FormatadorDataHora
```

## 5. Estruturas de Dados e Análise Big-O

### Justificativa da entidade na Lista Duplamente Encadeada
A entidade principal que justifica a `ListaDuplamenteEncadeada` é **`Paciente`** (além dos registros de `Profissional`, `Especialidade`, `Agendamento` e `Atendimento`), pois exige:
1. Preservação da **ordem de inclusão**;
2. **Navegação bidirecional** (do início ao fim e do fim ao início via `NavegadorBidirecional`, corrigindo a alternância `next`/`previous` do `ListIterator`);
3. **Remoção lógica** (`aplicarRemocaoLogica`), mantendo o nó na lista para preservar o histórico de atendimentos de pacientes inativos.

### Política Anti-Inanição (RF16)
Cada especialidade mantém **3 filas FIFO independentes** (`ALTA`, `MEDIA` e `BAIXA`). A ordem padrão atende `ALTA` → `MEDIA` → `BAIXA`, mas dois contadores internos garantem justiça:
1. O primeiro paciente da fila `BAIXA` é promovido automaticamente após **3 chamadas prioritárias consecutivas** (`ALTA`/`MEDIA`) sempre que houver alguém aguardando em `BAIXA`;
2. O primeiro paciente da fila `MEDIA` é promovido automaticamente após **3 chamadas `ALTA` consecutivas** quando `BAIXA` não estiver pendente de promoção.
A exibição da fila (RF17) espelha exatamente esses mesmos contadores para mostrar a ordem real de chamada.

### Complexidade Assintótica (Big-O)

| Estrutura | Operação | Complexidade |
| :--- | :--- | :--- |
| **`ListaDuplamenteEncadeada<T>`** | `inserirNoInicio`, `inserirNoFim`, `tamanho`, `estaVazia` | **O(1)** |
| **`ListaDuplamenteEncadeada<T>`** | `avancar`, `voltar`, `atual` (`NavegadorBidirecional`) | **O(1)** |
| **`ListaDuplamenteEncadeada<T>`** | `buscarPrimeiro`, `buscarTodos`, `contem`, `obterPorIndice` | **O(n)** |
| **`ListaDuplamenteEncadeada<T>`** | `atualizar`, `aplicarRemocaoLogica` | **O(n)** busca + **O(1)** alteração |
| **`ListaDuplamenteEncadeada<T>`** | `listarDoPrimeiroAoUltimo`, `listarDoUltimoAoPrimeiro` | **O(n)** |
| **`Fila<T>` (`ArrayDeque`)** | `enfileirar` | **O(1) amortizado** |
| **`Fila<T>` (`ArrayDeque`)** | `desenfileirar`, `consultarFrente`, `tamanho`, `estaVazia` | **O(1)** |
| **`Fila<T>` (`ArrayDeque`)** | `contem`, `listarElementos` | **O(n)** |
| **`Pilha<T>` (`ArrayDeque`)** | `empilhar` | **O(1) amortizado** |
| **`Pilha<T>` (`ArrayDeque`)** | `desempilhar`, `consultarTopo`, `tamanho`, `estaVazia` | **O(1)** |
| **`Pilha<T>` (`ArrayDeque`)** | `listarDoTopoParaBase` | **O(n)** |
| **Tabela Hash (`AutenticacaoService`)** | `cadastrarUsuario`, `autenticar` | **O(1) médio** |

## 6. Como Compilar e Executar

### Windows (PowerShell)
```powershell
New-Item -ItemType Directory -Force -Path out | Out-Null
$files = Get-ChildItem -Path src -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac -encoding UTF-8 -d out $files
java -cp out main.Main
```

### Linux / macOS
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out main.Main
```

### Executar todas as suítes de teste
```powershell
java -cp out test.EstruturasDadosTest
java -cp out test.ExcecoesEUtilitariosTest
java -cp out test.ModelosDominioTest
java -cp out test.CadastrosRF01aRF07Test
java -cp out test.AgendamentoServiceTeste
java -cp out test.HistoricoServiceTeste
java -cp out test.HistoricoDesfazerTeste
java -cp out test.MenuAgendamentoTeste
java -cp out test.ServicosAtendimentoERelatoriosTest
java -cp out test.AutenticacaoServiceTest
```

## 7. Dados de Demonstração e Credenciais

Ao iniciar `main.Main`, o sistema carrega automaticamente:
* **Especialidades:** `ESP-001` (Cardiologia), `ESP-002` (Pediatria)
* **Profissionais:** `PRO-001` (Dr. João Silva), `PRO-002` (Dra. Maria Costa)
* **Pacientes:** `PAC-001` (Ana Lima), `PAC-002` (Bruno Souza), `PAC-003` (Carla Dias)
* **Agendamento:** `AG-001` (`PAC-001` com `PRO-001`)

**Credenciais de acesso:**
* **Recepção** (acesso operacional): login `recepcao` | senha `1234`
* **Coordenação** (acesso total, incluindo relatórios, indicadores e CSV): login `coordenacao` | senha `1234`

## 8. Limitações Conhecidas

* Os dados são mantidos apenas em memória durante a execução (sem persistência em banco de dados ao encerrar o console, exceto a exportação de relatórios em CSV).
* As buscas por código ou nome em `ListaDuplamenteEncadeada` têm complexidade linear **O(n)**, adequada ao volume de dados de uma simulação acadêmica em memória.
