# Estado do Projeto — NetBlock (Modernização UI + Correção Warnings)

## Contexto
O usuário quer:
1. Resolver os 3 warnings do build (package attribute, permissão duplicada, TYPE_PHONE depreciado)
2. Modernizar a aparência do app: mais moderno, responsivo para mobile e tablets, intuitivo e simples para qualquer pessoa

## Warnings a resolver
| # | Warning | Arquivo | Linha |
|---|---------|---------|-------|
| 1 | `package` attribute no AndroidManifest (não mais suportado; namespace está no build.gradle.kts) | AndroidManifest.xml | root tag |
| 2 | Permissão `FOREGROUND_SERVICE` declarada duplicadamente | AndroidManifest.xml | linhas 9 e 21 |
| 3 | `TYPE_PHONE` depreciado (Java) | FloatingToggleService.kt | linha 51 |

## Frentes de trabalho (arquivos exclusivos)
| Frente | Objetivo | Arquivos exclusivos | Status |
|--------|----------|---------------------|--------|
| W1 | Corrigir warnings do build | AndroidManifest.xml, FloatingToggleService.kt (apenas TYPE_PHONE) | PENDENTE |
| D2 | Design system moderno (cores, temas, tipografia, shapes) | values/themes.xml, values/colors.xml, values-night/themes.xml | PENDENTE |
| D3 | MainActivity moderna e responsiva | MainActivity.kt, activity_main.xml | PENDENTE |
| D4 | Botão flutuante moderno (overlay) | floating_button.xml, drawables do botão | PENDENTE |
| D5 | AppPickerActivity moderna e responsiva | AppPickerActivity.kt, activity_app_picker.xml, item_app_picker.xml (+ strings/colors/drawable de suporte e layout-w600dp) | CONCLUÍDA (XMLs válidos) |
| V6 | Build completo de verificação | (integração) | PENDENTE |

## PIDs
Controlados em `.subagents/`. Verificar `grep -l '^STATUS=RUNNING'` antes de encerrar.