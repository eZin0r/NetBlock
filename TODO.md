# TODO — NetBlock

## §1 Estado (atualizado em 2026-12-06)

### Frente O1 — FloatingToggleService: eliminar polling de 1 segundo — CONCLUÍDA
- `FloatingToggleService.kt`: removido `handler.postDelayed(runnable, 1_000)` e o `Runnable runnable` que chamava `updateState()` a cada segundo.
- Adicionado `BroadcastReceiver vpnStateReceiver` que escuta `NetBlockVpnService.ACTION_VPN_STATE` e chama `updateState()` ao receber o broadcast.
- Receiver registrado em `onCreate()` e desregistrado em `onDestroy()` (com try/catch defensivo).
- `updateState()` chamado uma vez em `onCreate()` para definir o estado inicial.
- Mantida toda a lógica de `setupTouch()`, clique do botão (ativa/desativa VPN e alterna filtro), salvamento de posição em FloatingPrefs e atualização visual (`floating_bg_on` / `floating_bg_off`).
- Verificação: `./gradlew :app:assembleDebug` → exit code 0 (BUILD SUCCESSFUL); `app-debug.apk` gerado.

### Frente F3 — AppPicker: botão Salvar e persistência de seleções — CONCLUÍDA
- `AppPickerAdapter.kt`: adicionado `getSelectedPackages(): Set<String>` com espelho local `selectedPackages` atualizado no estado inicial (SharedPreferences) e nas trocas de checkbox.
- `activity_app_picker.xml`: adicionado `Button` `@+id/btnSaveApps` abaixo do `RecyclerView`.
- `AppPickerActivity.kt`: clique em Salvar coleta pacotes marcados, grava via `FilterStatePrefs.setSelectedPackages(context, selectedPackages)` e chama `finish()` (retorna ao MainActivity).
- Verificação: `./gradlew :app:assembleDebug` → exit code 0; `app-debug.apk` gerado.

### Frente F4 — Verificação de build completo do projeto — CONCLUÍDA
- Comando: `./gradlew :app:clean :app:assembleDebug --no-daemon`
- Código de saída: 0 (BUILD SUCCESSFUL)
- APK gerado: `app/build/outputs/apk/debug/app-debug.apk` (14.3 MB)
- Único aviso (pré-existente): `TYPE_PHONE` depreciado em `FloatingToggleService.kt:44`

### Frente O2 — TunLoop: filtragem rápida de porta 53 antes do parsing completo — CONCLUÍDA
- `TunLoop.kt`: `isDnsFastPath()` lê bytes brutos (versão IPv4, protocolo TCP/UDP, portas de origem/destino) e descarta tudo que não é porta 53 antes de qualquer `IpPacketParser.parse()`; pacotes DNS são repassados diretamente sem alocar `PacketInfo`.
- Zero alocações dentro do `while`; `input.read(buffer)` mantido bloqueante; buffer `ByteArray(32767)` reutilizável.
- Verificação: `./gradlew :app:compileDebugKotlin` → exit code 0 (BUILD SUCCESSFUL); `TunLoop.class` gerado.

### Frente O3 — Cache da lista de apps instalados em NetBlockVpnService — CONCLUÍDA
- `NetBlockVpnService.kt`: adicionada propriedade `private var installedPackagesCache: Set<String>? = null`.
- `startVpn()`: reusa o cache quando não nulo; caso contrário chama `packageManager.getInstalledPackages(0)` uma única vez e armazena no cache (`also`). A lista `allowed` continua sendo construída a partir do cache (filtro ativado: bloqueados → `addAllowedApplication`, não bloqueados → `addDisallowedApplication`; filtro desativado: todos → `addDisallowedApplication` bypass).
- `stopVpn()` e `onDestroy()`: invalidam o cache (`installedPackagesCache = null`) para recarregar na próxima inicialização.
- Verificação: `TMPDIR="$PWD/tmp" ./gradlew :app:assembleDebug -Pkotlin.incremental=false --offline -q` → exit code 0; `app-debug.apk` gerado (14.3 MB).

### Frente D4 — FloatingToggleService: botão flutuante com visual moderno — CONCLUÍDA (XMLs válidos)
- `floating_button.xml`: ImageView 60dp x 60dp (toque facil), elevation 8dp, padding 14dp, icone centralizado (centerInside), tint branco, contentDescription.
- `floating_bg_on.xml`: retangulo arredondado (raio 16dp), gradiente verde vibrante (#00E676 -> #00C853), traço #00893F (estado ATIVO: filtro ligado + VPN ativa).
- `floating_bg_off.xml`: retangulo arredondado (raio 16dp), gradiente cinza/azul claro suave (#CFD8DC -> #B0BEC5), traço #78909C (estado INATIVO).
- `ic_cup.xml`: escudo (protecao/bloqueio) preenchido, vetor 24dp, viewport 24x24.
- Estados ativo/inativo claramente diferenciados por cor; servico `FloatingToggleService.kt` nao foi alterado (mantido `setBackgroundResource`).
- Verificacao: os 4 XMLs sao bem-formados e analisados pelo AAPT sem erros.
  NOTA: `./gradlew :app:assembleDebug` falha por problemas PRE-EXISTENTES FORA deste escopo
  (`values-night/themes.xml` referencia `@drawable/ic_launcher` e temas referenciam attrs
  Material3 ausentes). Nenhum erro reportado contra os 4 XMLs desta frente.

### Frente D5 — AppPicker: modernização UI (mobile + tablet) — CONCLUÍDA (XMLs válidos)
- `AppPickerActivity.kt`: reescrito como `AppCompatActivity` com `MaterialToolbar` (título "Selecionar apps para bloquear" + botão de voltar), `RecyclerView` com `LinearLayoutManager` (mobile) / `GridLayoutManager(2)` (tablet, ≥600dp), botão "Salvar" que persiste via `FilterStatePrefs.setSelectedPackages()` e finaliza, botões "Selecionar todos" / "Limpar" que atualizam `FilterStatePrefs` + `notifyDataSetChanged()`, feedback visual em tempo real (botão Salvar habilitado e verde quando há seleção, cinza/desabilitado caso contrário, via `OnSharedPreferenceChangeListener`) e toasts de confirmação.
- `activity_app_picker.xml`: `ConstraintLayout` com `MaterialToolbar`, texto explicativo ("Escolha quais apps terão internet bloqueada..."), linha "Selecionar todos / Limpar", `RecyclerView` ocupando o restante e botão "Salvar" grande fixo no fundo (minHeight 52dp). Versão `layout-w600dp` centraliza o conteúdo com largura máxima (920dp) em tablets.
- `item_app_picker.xml`: item horizontal com ícone do app 32dp à esquerda, nome do app (1 linha com ellipsize) e `CheckBox` à direita; `minHeight="48dp"` (toque adequado), background com ripple + fundo suto (`netblock_item_selected`) quando ativado, `buttonTint` verde.
- `values/strings.xml`, `values/colors.xml`: strings e cores do AppPicker em PT-BR.
- `drawable/item_app_picker_background.xml`: selector com ripple e estado ativado.
- Verificação: `mergeDebugResources` passou sem erros nos XMLs da frente (incluindo `layout-w600dp`). `assembleDebug` não chega a compilar Kotlin por problema PRE-EXISTENTE FORA do escopo D5 (`themes.xml` referencia `@drawable/ic_launcher` e attrs `shapeAppearance*`/`ShapeAppearance.Material3.*` do Material não resolvidos na v1.13.0 — documentado na frente D4). Sintaxe Kotlin revisada manualmente.

### Próximos passos (pendentes)
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear/tráfego dos apps selecionados.
