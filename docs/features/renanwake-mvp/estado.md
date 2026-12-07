# RenanWake MVP

- Nível: 2 (app novo, várias telas, câmera e agendamento)
- Etapa: 5 de 7 Construir
- Próximo passo: construir tarefas 1 a 5 · sozinho
- Branch e PR: feat/renanwake-mvp · ainda não
- Protótipo: "Duolingo escuro" (paleta verde #58CC02, laranja #FF9600, azul #1CB0F6 sobre #131F24, botões 3D, Nunito)
- Go: 07/12/2026 14:58 por Renan (card "Kotlin + ML Kit (Recomendado)", que era o Go com o plano atual)
- PROD: não se aplica (APK no GitHub Releases)
- Atualizado: 07/12/2026 14:50

## Decisões
| Data | Decisão | Por quê | Quem decidiu |
|---|---|---|---|
| 07/12/2026 | Celular no chão, à frente, câmera frontal | Mais prático, como no Pushy | Renan |
| 07/12/2026 | Emergência: conta difícil após 3 min | Saída se a câmera falhar ou houver lesão | Renan |
| 07/12/2026 | Sem soneca | O objetivo é levantar | Renan |
| 07/12/2026 | 10 flexões por padrão | Acorda sem virar treino | Renan |
| 07/12/2026 | Incluir sequência de dias (🔥 e semana) com histórico local simples | Motivação diária, estilo Duolingo | Renan |
| 07/12/2026 | UI moderna inspirada em Pushy/Duolingo; direção editorial descartada | Pedido do Renan; escolhido "Duolingo escuro" após 2 rodadas (7 variações) | Renan |
| 07/12/2026 | Kotlin + Compose + CameraX + ML Kit, GPL-3.0, APK via Releases (Rust descartado) | Detecção já é nativa na GPU; APIs de alarme só em Kotlin | Renan |

## Tarefas e provas
| # | Tarefa | Depende de | Cenário (ação → resultado) | Prova | Nível | Resultado |
|---|---|---|---|---|---|---|
| 1 | Esqueleto Gradle/Compose, versão na UI, workflow `apk.yml` (build + teste unitário + Release) | — | push → APK no Release | CI verde + release | Sonnet | |
| 2 | `PushupCounter` puro + testes unitários | 1 | 5 e 4 (lógica) | teste unitário no CI | Opus | passou (local: 17 testes); vídeos reais: 3/3 no frontal de câmera fixa, meias-flexões ignoradas |
| 3 | Alarmes: modelo, persistência, lista/edição, agendamento, boot, repetição | 1 | 1, 7, 8, 9 | teste unitário do próximo disparo + uso no Poco | Sonnet | |
| 4 | Disparo: foreground service, som em loop, tela cheia sobre o bloqueio | 3 | 2, 3 | uso no Poco | Sonnet | |
| 5 | Tela de flexões: CameraX + ML Kit + contador + emergência após 3 min | 2, 4 | 4, 6 | uso no Poco (você fazendo flexões) | Sonnet | |
| 6 | UI "Duolingo escuro" + sequência de dias (histórico local) | 1–5 | 1, 4 + tela Concluído com 🔥 | print no CI/emulador + uso no Poco | Sonnet | |

## Pendências e fora de escopo
- Soneca, modo de lado, estatísticas além da sequência.
- Prova real (cenários 2 a 9) depende de você instalar o APK no Poco X5 Pro.
- Teste com vídeos do YouTube (07/12/2026, MediaPipe BlazePose): frontal com câmera fixa `moozgJ7WwfQ` 3/3; frontal com câmera em movimento `DP8LBgo9l2Q` 0/2 (rejeitado como celular mexendo, de propósito; sem a trava, 2/2); vistas de lado e 3/4 ficam fora do escopo (largura dos ombros some, confiança < 0,5).

## Retro
-
