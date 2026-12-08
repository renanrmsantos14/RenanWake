# Gestão de flexões: treino livre, registro manual e progresso

## Objetivo
O RenanWake deixa de servir só para desligar o alarme: a pessoa registra flexões a qualquer hora (com a câmera ou digitando), vê o total do dia contra uma meta e acompanha o progresso. O alarme continua igual e vira uma das origens do registro.

## Fora de escopo
Planos de treino, variações de flexão, lembretes, conquistas, editar um registro (só excluir), sincronização ou qualquer acesso à internet novo, mudança nos limiares do contador.

## Cenários de aceite
1. Abrir o app → abre na aba **Hoje**: total de flexões do dia num anel contra a meta diária, botões "Treinar agora" e "Registrar flexões", semana da sequência e os registros de hoje com hora, quantidade e origem.
2. Barra inferior com **Hoje · Progresso · Alarmes** → cada aba troca a tela; Voltar numa aba que não é Hoje volta para Hoje; a engrenagem de Configurações segue no topo.
3. "Treinar agora" → abre a câmera sem alarme tocando, com o mesmo esqueleto, comandos, bipes e voz; o contador não tem meta e mostra só o número.
4. No treino, tocar em "Terminar" (ou Voltar) com 1 flexão ou mais → grava um registro de origem **treino** e mostra a tela de concluído com o total da série, o total do dia e a sequência. Com 0 flexões → sai sem gravar nada.
5. "Registrar flexões" → pede a quantidade (1 a 500), grava um registro de origem **manual** e o anel do dia sobe na hora.
6. Qualquer registro com flexões (alarme, treino ou manual) marca o dia na sequência. A meta diária não muda a sequência.
7. Emergência no alarme → continua zerando a sequência; um treino depois, no mesmo dia, começa uma sequência nova de 1 dia.
8. Aba **Progresso** → gráfico de barras por dia (7 ou 30 dias), totais da semana, do mês e geral, melhor dia, maior série e maior sequência; abaixo, o histórico agrupado por dia com a origem de cada registro.
9. No histórico, excluir um registro → pede confirmação, remove e recalcula totais e sequência.
10. Configurações → "Meta diária" (10 a 500, padrão 30) muda o anel da aba Hoje.
11. Aba **Alarmes** → lista, edição, permissões e aviso de atualização funcionam como hoje.
12. Alarme tocando → comportamento idêntico ao de hoje (meta do alarme, Emergência, tela sobre o bloqueio); o registro sai com origem **alarme**.
13. Backup exportado numa versão antiga → restaura; os registros entram como origem alarme. Backup novo leva origem e meta diária.

## Dados
- `history/Streak.kt` · `Wake` ganha `source: Source` (`ALARM`, `TRAINING`, `MANUAL`). No JSON, chave `"s"` (`"a"`, `"t"`, `"m"`); ausente = `ALARM`. Emergência continua sendo `ALARM` com 0 flexões.
- `HistoryStore.MAX_ENTRIES` sobe de 400 para 5000 (vários registros por dia); novo `remove(wake)`.
- `settings/Settings.kt` · `dailyGoal: Int = 30`, faixa `10..500`, incluído no backup. `Backup.VERSION` continua 1 (campos novos são opcionais na leitura).
- `history/Stats.kt` (novo, puro): total por dia, semana (segunda a domingo), mês, geral, melhor dia, maior série, maior sequência, série dos últimos N dias para o gráfico.

## Quem depende do que muda
| Alterado | Dependentes | Tratamento |
|---|---|---|
| `Wake` / `HistoryStore.encode/decode` | `RingViewModel`, `Backup`, `AlarmsViewModel`, `Streaks`, testes `StreaksTest`, `BackupTest` | cenários 6, 7, 12, 13 |
| `AlarmListScreen` (deixa de ser a tela inicial) | `AlarmsApp`, `ScreenshotTest` (prints `lista*`) | cenários 2 e 11; prints novos |
| `RingScreen` (ganha modo sem meta) | `RingActivity`, `Coach`, `Command`, `ScreenshotTest` (prints `flexoes*`) | cenários 3 e 12; prints do alarme não podem mudar |
| `Settings` | `SettingsStore`, `SettingsScreen`, `Backup`, `SettingsScreenshotTest` | cenários 10 e 13 |

## Irreversível
Nada. O histórico só ganha um campo opcional; a versão antiga do app ainda lê o JSON novo (ignora `"s"`).

## Como se prova
Testes unitários e prints do Roborazzi no CI (nível 4). Câmera, bipes, gravação real e navegação no aparelho só no celular (nível 5), depois do release.
