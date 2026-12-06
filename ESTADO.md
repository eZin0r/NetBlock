# Estado do Projeto — NetBlock (Otimização de Bateria)

## Contexto
O usuário reporta consumo excessivo de bateria. Pontos críticos identificados:

| # | Problema | Arquivo | Impacto |
|---|----------|---------|---------|
| 1 | Polling de 1s via handler.postDelayed chamando updateState() | FloatingToggleService.kt | Acorda CPU a cada segundo |
| 2 | TunLoop faz parsing IP de cada pacote do TUN | TunLoop.kt | CPU ativa por pacote |
| 3 | getInstalledPackages() toda reinicialização de VPN | NetBlockVpnService.kt | Operação pesada repetida |
| 4 | Logs Log.e/Log.d em produção | Vários | Desperdício de I/O e CPU |

## Frentes de otimização
| Frente | Objetivo | Arquivos exclusivos | Status |
|--------|----------|---------------------|--------|
| O1 | Eliminar polling 1s no FloatingToggleService; usar broadcast receiver reativo | FloatingToggleService.kt | PENDENTE |
| O2 | Otimizar TunLoop: reduzir parsing desnecessário, buffer adequado | TunLoop.kt | CONCLUÍDA |
| O3 | Cachear lista de apps no NetBlockVpnService; evitar getInstalledPackages repetido | NetBlockVpnService.kt | PENDENTE |
| O4 | Build completo assembleDebug após otimizações | (integração) | PENDENTE |

## PIDs
Controlados em `.subagents/`. Verificar `grep -l '^STATUS=RUNNING'` antes de encerrar.