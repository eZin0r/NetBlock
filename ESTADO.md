# Estado do Projeto — NetBlock

## Contexto
Projeto Android de firewall local (VPN). Objetivo do usuário:
- Bloquear comunicação de apps selecionados, mas manter DNS (porta 53) acessível
- O FAB de ativação deve ser um overlay de serviço de acessibilidade

## Problemas identificados (da análise de código)
| # | Problema | Arquivo(s) | Severidade |
|---|----------|------------|------------|
| 1 | TunLoop é passthrough — não filtra pacotes; `IpPacketParser` nunca é usado | `TunLoop.kt`, `IpPacketParser.kt` | Crítica |
| 2 | Lógica de bloqueio invertida: bloqueados usam `addAllowedApplication`, não-bloqueados usam `addDisallowedApplication` | `NetBlockVpnService.kt` | Crítica |
| 3 | Sem exceção de DNS (porta 53) para apps bloqueados | `TunLoop.kt`, `NetBlockVpnService.kt` | Crítica |
| 4 | FloatingToggleService é `Service` comum, não `AccessibilityService` | `FloatingToggleService.kt`, `AndroidManifest.xml` | Alta |
| 5 | AppPickerActivity não salva seleções (sem botão de salvar) | `AppPickerActivity.kt`, `activity_app_picker.xml` | Média |
| 6 | `FilterVpnService` existe mas não está registrado no manifest | `FilterVpnService.kt`, `AndroidManifest.xml` | Baixa |

## Frentes de trabalho
| Frente | Objetivo | Arquivos exclusivos | Agente | Status |
|--------|----------|---------------------|--------|--------|
| F1 | Firewall VPN + DNS passthrough (porta 53) | `NetBlockVpnService.kt`, `TunLoop.kt`, `IpPacketParser.kt` | general | PENDENTE |
| F2 | Converter FloatingToggleService em AccessibilityService overlay | `FloatingToggleService.kt`, `AndroidManifest.xml` | general | CONCLUÍDA |
| F3 | Corrigir AppPickerActivity para salvar seleções | `AppPickerActivity.kt`, `activity_app_picker.xml` | general | PENDENTE |
| F4 | Verificação de build (`assembleDebug`) | Todos | build-error-resolver | PENDENTE |

## Modelos
Não especificado `--modelos` pelo usuário → modelo padrão do subagente.

## PIDs
Controlados em `.subagents/`. Verificar `grep -l '^STATUS=RUNNING' ./.subagents/*.pid` antes de encerrar.