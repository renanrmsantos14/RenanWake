# Gestão de flexões (treino livre, registro manual e progresso)

- Nível: 2 (várias telas, modelo de dados do histórico muda, não cabe numa sessão)
- Etapa: 7 de 7 Entregar e retro
- Próximo passo: Renan testa no celular (treino real, bipes, alarme) e responde `ok` para o merge do PR 9 · com Renan
- Branch e PR: t3/gestao-total-flexoes · https://github.com/renanrmsantos14/RenanWake/pull/9
- Protótipo: sem protótipo (3 abas escolhidas no card; telas seguem o "Duolingo escuro" e os componentes que já existem; prints saem do CI)
- Go: 08/12/2026 13:06 por Renan (clique no card)
- PROD: não se aplica (APK no GitHub Releases)
- Atualizado: 08/12/2026 13:40

## Decisões
| Data | Decisão | Por quê | Quem decidiu |
|---|---|---|---|
| 08/12/2026 | Primeira entrega: treino livre com câmera, registro manual e tela de progresso (dia/semana/mês, recorde, meta diária) | "gestão total" sem corte não tem fim; planos e conquistas ficam para depois | Renan (card) |
| 08/12/2026 | Tela inicial com flexões no centro; alarmes viram seção secundária | o app deixa de depender do alarme | Renan (card) |
| 08/12/2026 | Registro manual conta para a sequência, marcado com a origem (alarme, treino, manual) | registrar sem câmera é parte do uso | Renan (card) |
| 08/12/2026 | Treino sempre livre: conta até tocar em Terminar, sem meta | escolha dele | Renan (card) |
| 08/12/2026 | Meta diária é só o anel do dia; qualquer flexão mantém a sequência | sem punição | Renan (card) |
| 08/12/2026 | Emergência continua zerando a sequência, mesmo com treino depois no mesmo dia | regra de hoje mantida | Renan (card) |
| 08/12/2026 | Navegação em 3 abas embaixo: Hoje · Progresso · Alarmes | escolha dele | Renan (card) |
| 08/12/2026 | Meta diária padrão 30 (10 a 500); manual de 1 a 500; excluir registro com confirmação, sem editar; diagnóstico também grava no treino | assumido para não travar; tudo ajustável em Configurações ou em PR seguinte | Renan Code (assumido) |

## O que existe hoje (lido no código em 08/12/2026)
- `history/HistoryStore.kt`: lista `Wake(date, time, pushups)` em JSON no DataStore, limite de 400; 0 flexões = Emergência.
- `history/Streak.kt`: sequência = dias seguidos com registro; cada Emergência apaga o que veio antes.
- `ring/RingViewModel.kt` + `RingState`: o contador só existe dentro do alarme tocando (meta fixa do alarme, vigia `RingState.active`).
- `ui/AlarmsApp.kt`: navegação por estado (lista de alarmes, edição, configurações), sem abas.
- `backup/Backup.kt`: exporta e restaura alarmes, configurações e histórico.

## Tarefas e provas
| # | Tarefa | Depende de | Cenário (ação → resultado) | Prova | Nível | Resultado |
|---|---|---|---|---|---|---|
| 1 | Dados: `Source` no `Wake`, limite 5000, `remove`, `Stats.kt`, `dailyGoal` em `Settings` e no backup | — | 6, 7, 13 | testes `StreaksTest`, `StatsTest`, `HistoryStoreTest`, `BackupTest` no CI | 4 | passou (CI em 9f74005, 113 testes) |
| 2 | Navegação em 3 abas, aba Hoje (anel, botões, registros do dia), diálogo "Registrar flexões", "Meta diária" em Configurações | 1 | 1, 2, 5, 10, 11 | prints `hoje`, `hoje-vazio`, `registrar`, `alarmes`, `configuracoes` no CI; uso no celular | 4 → 5 | passou no CI (prints conferidos); celular pendente |
| 3 | Treino livre: `TrainActivity` + `TrainViewModel`, `RingScreen` em modo sem meta, Terminar, tela de concluído do treino | 1 | 3, 4, 12 | teste do ViewModel (0 flexões não grava), prints `treino` e `treino-concluido`; prints `flexoes*` do alarme sem diferença; uso no celular | 4 → 5 | passou no CI (prints do alarme idênticos byte a byte aos de antes); celular pendente |
| 4 | Aba Progresso: gráfico 7/30 dias, totais, recordes, histórico por dia com origem e excluir | 1, 2 | 8, 9 | prints `progresso`, `progresso-vazio`, `excluir` no CI; uso no celular | 4 → 5 | passou no CI (prints conferidos); celular pendente |

Modelo: Sonnet nas quatro. Tarefas 2 e 3 em paralelo (arquivos separados; ponto de contato combinado: `TrainActivity.intent(context)`); a 4 depois da 2.

## Revisão (Opus, diff inteiro, 08/12/2026)
- Corrigidos em 9f74005: treino derrubava a câmera do alarme (`unbindAll` ao sair); Voltar preso no resumo do treino; série perdida ao sair do app no meio do treino; excluir uma Emergência devolvia a sequência (agora Emergência não tem lixeira); campo manual cortava em 3 dígitos; backup com quantidade absurda estourava a soma; "hoje" calculado em dois lugares.
- Não corrigidos (baixos): `remove` apaga o último registro idêntico (mesma data, hora, quantidade e origem), que pode não ser o tocado; o diálogo de exclusão some se a tela for recriada; os bipes do treino saem no volume de alarme.

## Pendências e fora de escopo
- Nível 5 (celular): treino real com câmera, bipes, alarme tocando sem mudança, alarme disparando durante um treino.
- Planos de treino, variações de flexão, lembretes e conquistas: fora desta entrega.

## Retro
- Quatro tarefas escritas por subagentes sem compilar localmente; o CI compilou de primeira e falhou só num teste de empate (regra "mais recente vence" não estava no brief do teste).
- O achado mais sério (câmera do alarme derrubada pelo treino) só apareceu na revisão crítica do diff, não em teste: componente compartilhado merece `graphify affected` antes de reutilizar.
- Prints do CI idênticos byte a byte são prova barata de "não mexeu no alarme"; vale repetir.
