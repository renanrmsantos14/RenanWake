# Configurações, comandos na tela de flexões e diagnóstico

- Nível: 2 (várias telas, pedido amplo, não cabe numa sessão)
- Etapa: 5 de 7 Construir
- Próximo passo: tarefas 2 a 7 em dois subagentes Sonnet (telas de configuração; tela do alarme e serviço) · sozinho
- Branch e PR: feat/configuracoes-e-diagnostico · ainda não
- Protótipo: sem protótipo (tela de lista padrão, com os componentes que já existem; prints saem do CI)
- Go: 07/12/2026 19:11 por Renan (clique no card)
- PROD: ainda não
- Atualizado: 07/12/2026 19:25

## Decisões
| Data | Decisão | Por quê | Quem decidiu |
|---|---|---|---|
| 07/12/2026 | Configurações em quatro grupos: Detecção, Alarme, Emergência, Geral | pedido "mais configurações" | Renan (card) |
| 07/12/2026 | Falha a atacar: flexão válida que não conta | uso real | Renan (card) |
| 07/12/2026 | Medir a detecção por modo diagnóstico (poses gravadas no celular) | o vídeo de referência já dá 8 de 8; falta dado do detector real | Renan (card) |
| 07/12/2026 | Sem soneca | mantém a regra do app | Renan (card) |
| 07/12/2026 | Comandos na tela: Espere, Desça, Suba agora | pedido dele no card | Renan |
| 07/12/2026 | Os 30% ficam para PR seguinte, medidos contra o diagnóstico | sem linha de base não há como afirmar 30% | Renan Code (assumido, dito no chat) |

## Tarefas e provas
| # | Tarefa | Depende de | Cenário (ação → resultado) | Prova | Nível | Resultado |
|---|---|---|---|---|---|---|
| 1 | `settings/Settings.kt` + `SettingsStore` (DataStore) e rigor → `PushupCounter.Config` | — | cenário 2 | `rigorFacilContaDescidaMaisRasaQueONormalRecusa`, `rigorRigidoRecusaDescidaQueONormalConta`, `DiagnosticCsvTest`: OK (29 tests) local | 4 | passou |
| 2 | Tela de Configurações + engrenagem na lista | 1 | cenário 1 | print do CI | 4 | não provado |
| 3 | Comandos ESPERE / DESÇA / SUBA AGORA, bipe e voz | 1 | cenário 3 | prints do CI; som no celular | 4 | não provado |
| 4 | Emergência: desligar e número de contas | 1 | cenário 4 | teste unitário + print | 4 | não provado |
| 5 | Volume crescente e vibração no `AlarmService` | 1 | cenário 5 | só no celular | 5 | não provado |
| 6 | Diagnóstico: gravação, limite de 20, compartilhar e apagar | 1 | cenário 6 | teste do formato + replay local; compartilhar no celular | 4 | não provado |
| 7 | Backup e restauração; procurar atualização manual | 1, 2 | cenários 7 e 8 | teste de ida e volta do JSON; resto no celular | 4 | não provado |

Modelo: Sonnet nas tarefas 2 a 7; tarefa 1 na sessão principal.

## Pendências e fora de escopo
- Ajuste dos limiares com meta de 30%: PR seguinte, depois de alguns dias de diagnóstico.
- Soneca: fora.

## Retro
-
