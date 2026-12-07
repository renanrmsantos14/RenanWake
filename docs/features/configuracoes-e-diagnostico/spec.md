# Configurações, comandos na tela de flexões e diagnóstico

## Objetivo
Dar controle do app (tela de Configurações), dizer com clareza o que fazer a cada momento da flexão (Espere, Desça, Suba agora) e gravar dados reais do celular para medir e depois melhorar a contagem. Falha relatada: flexão válida que não conta.

## Fora de escopo
- Soneca (decidido: sem soneca).
- Ajuste fino dos limiares do contador com meta de 30%: vem em PR seguinte, medido contra os arquivos de diagnóstico. Este PR não promete os 30%.
- Tema claro, idioma, nuvem.

## Configurações (DataStore `settings`, valores padrão = comportamento de hoje)
| Grupo | Item | Padrão | Efeito |
|---|---|---|---|
| Detecção | Rigor: Fácil / Normal / Rígido | Normal | Fácil aceita descida mais rasa (`downRatio` 0,65, `deepRatio` 0,50, cotovelo ≤ 125°); Rígido exige mais (0,50 / 0,35 / 100°) |
| Detecção | Bipe a cada flexão contada | ligado | som curto por cima do alarme |
| Detecção | Falar os comandos | desligado | voz do sistema diz "Desça", "Suba", o número contado |
| Alarme | Volume crescente | desligado | começa baixo e chega ao máximo em 30 s |
| Alarme | Vibração | desligado | vibra em padrão enquanto toca |
| Emergência | Permitir saída de emergência | ligado | desligado: o botão some da tela do alarme |
| Emergência | Número de contas | 5 | 3 a 10 |
| Geral | Flexões padrão de alarme novo | 10 | 1 a 50 |
| Geral | Backup | — | exporta e restaura alarmes, histórico e configurações num arquivo JSON |
| Geral | Procurar atualização | — | consulta na hora, ignorando o intervalo de 1 h |
| Diagnóstico | Gravar diagnóstico | desligado | grava os números das poses de cada alarme |

## Comandos na tela de flexões
A faixa de instrução deixa de descrever o estado ("EM CIMA", "EMBAIXO") e passa a mandar:
- Calibrando → **ESPERE** · "Fique parado com os braços esticados" + barra.
- Em cima → **DESÇA**.
- No fundo (profundidade atingida) → **SUBA AGORA**.
- Sem corpo → **ESPERE** · "Não vejo você: enquadre ombros e mãos".
- Depois de "Não contou": o motivo fica por ~2 s e volta ao comando.

## Diagnóstico
- Ligado, cada alarme grava `files/diagnostics/<data-hora>.csv`: por quadro, tempo, os pontos usados (ombros, cotovelos, pulsos, nariz com confiança), fase, sinal, contagem e evento; no cabeçalho, versão do app, rigor e meta. Só números, sem imagem.
- Guarda os 20 últimos. Configurações mostram quantos há, com **Compartilhar** (zip, pela folha de compartilhamento do Android) e **Apagar**.
- O formato é o mesmo do replay usado nos testes, para medir flexões perdidas com o detector real do celular.

## O que depende do que muda
- `PushupCounter.Config` passa a vir do rigor: testes atuais rodam no Normal e não mudam.
- `AlarmService` (volume, vibração), `RingViewModel` (contas, emergência, diagnóstico), `AlarmsViewModel` (padrão de flexões, atualização manual), `AlarmListScreen` (ícone de engrenagem), `RingScreen` (faixa de comando, botão de emergência).
- Manifest: permissão `VIBRATE`; o `FileProvider` existente ganha a pasta de diagnóstico e de backup.

## Cenários de aceite
1. Engrenagem na lista → abre Configurações com os cinco grupos; mudar um item e reabrir o app → valor mantido.
2. Rigor Fácil → flexão que desce a 60% da base conta; no Normal, não conta.
3. Tela de flexões → mostra ESPERE na calibração, DESÇA em cima, SUBA AGORA no fundo.
4. Emergência desligada → sem botão na tela do alarme; número de contas 3 → libera na terceira certa.
5. Volume crescente e vibração ligados → alarme começa baixo, sobe e vibra.
6. Diagnóstico ligado → um alarme gera um arquivo; Compartilhar envia o zip; o arquivo roda no replay.
7. Backup exportado e restaurado → mesmos alarmes, histórico e configurações.
8. Procurar atualização → mostra "Você está na versão mais recente" ou o cartão de versão nova.

## Irreversível
Restaurar backup substitui alarmes, histórico e configurações do aparelho: pede confirmação.
