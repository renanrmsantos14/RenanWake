# Configurações, comandos na tela de flexões e diagnóstico

- Nível: 2 (várias telas, pedido amplo, não cabe numa sessão)
- Etapa: 7 de 7 Entregar
- Próximo passo: ok do Renan para o merge do PR 7; depois, prova no celular · com você
- Branch e PR: feat/configuracoes-e-diagnostico · https://github.com/renanrmsantos14/RenanWake/pull/7
- Protótipo: sem protótipo (tela de lista padrão, com os componentes que já existem; prints saem do CI)
- Go: 07/12/2026 19:11 por Renan (clique no card)
- PROD: ainda não
- Atualizado: 07/12/2026 19:50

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
| 2 | Tela de Configurações + engrenagem na lista | 1 | cenário 1 | prints `depois-lista.png` e `depois-configuracoes.png` (CI run 47932875109); persistência só no celular | 4 | passou (local) |
| 3 | Comandos ESPERE / DESÇA / SUBA AGORA, bipe e voz | 1 | cenário 3 | `CommandTest` e prints `depois-flexoes-*.png` no CI; bipe e voz só no celular | 4 | passou (local) |
| 4 | Emergência: desligar e número de contas | 1 | cenário 4 | compila e print da Emergência no CI; fluxo só no celular | 3 | não provado |
| 5 | Volume crescente e vibração no `AlarmService` | 1 | cenário 5 | só no celular | 5 | não provado |
| 6 | Diagnóstico: gravação, limite de 20, compartilhar e apagar | 1 | cenário 6 | `DiagnosticCsvTest` no CI; gravação e compartilhamento só no celular | 4 | passou (local) |
| 7 | Backup e restauração; procurar atualização manual | 1, 2 | cenários 7 e 8 | `BackupTest` (ida e volta, arquivo inválido recusado) no CI; restaurar e procurar atualização só no celular | 4 | passou (local) |

Modelo: Sonnet nas tarefas 2 a 7; tarefa 1 na sessão principal.

## Pendências e fora de escopo
- Ajuste dos limiares com meta de 30%: PR seguinte, depois de alguns dias de diagnóstico.
- Soneca: fora.

## Revisão
- Revisão crítica (Opus) do diff: 1 crítico (Emergência desligada + câmera sem funcionar = alarme sem saída) e 2 altos (backup com alarme inválido), corrigidos no commit 9149d55. Segurança: restauração de backup validada e limitada a 1 MB; FileProvider só leitura, restrito a `cache/share` e `cache/updates`.
- Não corrigido (baixo): volume original pode se perder se o processo morrer durante o toque (já existia); voz não repete "Desça" logo depois de falar o número.

## Retro
- Texto do comando foi cortado no primeiro print ("SUBA"): o subagente avisou a dúvida e só o print mostrou. Print do CI olhado antes de dizer pronto pegou.
- Dois subagentes no mesmo checkout com arquivos separados funcionaram e compilaram de primeira no CI.
