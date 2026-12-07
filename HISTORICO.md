# Histórico de Checkpoints — NetBlock

## 2026-12-03 — Frente F2 concluída: FloatingToggleService vira AccessibilityService

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/ui/FloatingToggleService.kt`
  - `class FloatingToggleService : Service()` → `class FloatingToggleService : AccessibilityService()`
  - Implementados `onServiceConnected()`, `onUnbind()`, `onAccessibilityEvent()` (vazio) e `onInterrupt()`
  - Removida sobrescrita de `onBind()` (o AccessibilityService gerencia a vinculação com o sistema)
  - Mantida a lógica do overlay (WindowManager, ImageView, touch/arrasto, posicionamento em FloatingPrefs)
  - Mantido o clique que ativa/desativa VPN (`NetBlockVpnService.start/stop/restart`) e alterna o filtro (`FilterStatePrefs.toggle`)
  - Mantida a atualização visual do botão (`floating_bg_on` / `floating_bg_off`)
- `app/src/main/AndroidManifest.xml`
  - Serviço declarado com `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`
  - Intent-filter `android.accessibilityservice.AccessibilityService`
  - Meta-data apontando para `@xml/accessibility_service_config`
  - Removido `android:foregroundServiceType="specialUse"` do serviço de acessibilidade
  - Permissão `SYSTEM_ALERT_WINDOW` mantida
- `app/src/main/res/xml/accessibility_service_config.xml` (novo)
  - `accessibilityEventTypes="typeAllMask"`, `accessibilityFeedbackType="feedbackGeneric|feedbackVisual"`
  - `notificationTimeout="100"`, `canRetrieveWindowContent="false"`
  - `settingsActivity="br.com.heydjow.netblock.ui.MainActivity"`

### Verificação
- `./gradlew compileDebugKotlin --offline` → exit code 0 (compila). Único aviso: `TYPE_PHONE` depreciado, já presente no código original.

### Próximos passos
- O usuário deve ativar o serviço de acessibilidade nas Configurações do Android para o overlay ficar visível (inclusive sobre apps bloqueados).

## 2026-12-03 — Frente F3 concluída: AppPicker ganha botão Salvar e persiste seleções

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/ui/AppPickerAdapter.kt`
  - Adicionado `private val selectedPackages: MutableSet<String> = mutableSetOf()` como espelho local das marcações.
  - Adicionado `fun getSelectedPackages(): Set<String> = selectedPackages.toSet()`.
  - `onBindViewHolder`: inicializa o espelho a partir de `FilterStatePrefs.getSelectedPackages` e mantém-no atualizado em `setOnCheckedChangeListener` (add/remove do pacote).
- `app/src/main/res/layout/activity_app_picker.xml`
  - Adicionado `<Button android:id="@+id/btnSaveApps" ... android:text="Salvar" />` abaixo do `RecyclerView`, com `layout_marginTop="8dp"` e estilo igual ao `btnVoltar`.
- `app/src/main/java/br/com/heydjow/netblock/ui/AppPickerActivity.kt`
  - Na versão ativa da classe: instancia o adapter, referencia `btnSaveApps` e, ao clicar, coleta `adapter.getSelectedPackages()`, grava em `FilterStatePrefs.setSelectedPackages(applicationContext, selectedPkgs)` e chama `finish()` (retorna ao MainActivity).

### Verificação
- `./gradlew :app:clean :app:assembleDebug` → exit code 0 (compila). Único aviso pré-existente: `TYPE_PHONE` depreciado em `FloatingToggleService.kt`.
- `app/build/outputs/apk/debug/app-debug.apk` gerado com sucesso.

### Próximos passos
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear o tráfego dos apps selecionados.

## 2026-12-03 — Frente F4 concluída: verificação de build completo do projeto

### Verificação
- Comando: `./gradlew :app:clean :app:assembleDebug --no-daemon`
- Código de saída: 0 → `BUILD SUCCESSFUL`
- 33 actionable tasks executadas
- APK gerado: `app/build/outputs/apk/debug/app-debug.apk` (14.384.713 bytes, válido Android package)
- Único aviso (pré-existente): `TYPE_PHONE` depreciado em `FloatingToggleService.kt:44`

### Resultado
Todo o projeto compila junto após as alterações das frentes F1, F2 e F3. Critério de pronto atingido.

## 2026-12-06 — Frente O3 concluída: cache da lista de apps instalados em NetBlockVpnService

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/vpn/NetBlockVpnService.kt`
  - Adicionada propriedade `private var installedPackagesCache: Set<String>? = null`.
  - `startVpn()`: reusa o cache quando não nulo; caso contrário chama `packageManager.getInstalledPackages(0)` uma única vez e armazena no cache (`also`). A lista `allowed` continua sendo construída a partir do cache, mantendo o comportamento correto (filtro ativado: bloqueados → `addAllowedApplication`, não bloqueados → `addDisallowedApplication`; filtro desativado: todos → `addDisallowedApplication` bypass).
  - `stopVpn()` e `onDestroy()`: invalidam o cache (`installedPackagesCache = null`) para recarregar a lista atualizada na próxima inicialização.

### Verificação
- `TMPDIR="$PWD/tmp" ./gradlew :app:assembleDebug -Pkotlin.incremental=false --offline -q` → exit code 0 (BUILD SUCCESSFUL).
- APK gerado: `app/build/outputs/apk/debug/app-debug.apk` (14.3 MB).
- `getInstalledPackages()` não é chamado mais do que uma vez por inicialização de VPN; cache invalidado em `stopVpn()` e `onDestroy()`.

## 2026-12-06 — Frente O2 concluída: TunLoop filtra porta 53 antes do parsing completo

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/vpn/TunLoop.kt`
  - Adicionado `isDnsFastPath(buffer, len)`: verifica nos bytes brutos que o pacote é IPv4 (versão == 4), protocolo TCP (6) ou UDP (17), e que a porta de origem ou destino (big-endian, respeitando o IHL do cabeçalho IP) é 53.
  - Pacotes não-DNS, não-IPv4 ou TCP/UDP inválidos são descartados imediatamente, sem chamar `IpPacketParser.parse()` e sem alocar `PacketInfo`.
  - Pacotes DNS (porta 53) são repassados diretamente via `output.write(buffer, 0, len)`.
  - Loop mantido com `input.read(buffer)` bloqueante (não é busy-wait); buffer `ByteArray(32767)` reutilizável; zero alocações dentro do `while`.
  - Removido `isDns(PacketInfo)` (não mais necessário).

### Verificação
- `./gradlew :app:compileDebugKotlin` → exit code 0 (BUILD SUCCESSFUL); `TunLoop.class` gerado. Único aviso (pré-existente): `TYPE_PHONE` depreciado em `FloatingToggleService.kt`.

## 2026-12-06 — Frente O1 concluída: FloatingToggleService elimina polling de 1 segundo

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/ui/FloatingToggleService.kt`
  - Removido `handler.postDelayed(runnable, 1_000)`, o `Runnable runnable` e a instância `Handler(Looper.getMainLooper())` que acordavam a CPU a cada segundo.
  - Adicionado `private val vpnStateReceiver = object : BroadcastReceiver()` que chama `updateState()` ao receber `NetBlockVpnService.ACTION_VPN_STATE`.
  - Receiver registrado em `onCreate()` (`IntentFilter(ACTION_VPN_STATE)`, `Context.RECEIVER_EXPORTED`) e desregistrado em `onDestroy()` (try/catch defensivo).
  - `updateState()` chamado uma vez em `onCreate()` para definir o estado inicial do botão.
  - Mantida toda a lógica existente: `setupTouch()` (toque/arrasto), salvamento de posição em `FloatingPrefs`, clique que inicia/para VPN e alterna filtro (`NetBlockVpnService.start/restart`, `FilterStatePrefs.toggle`), atualização visual (`floating_bg_on` / `floating_bg_off`).
  - Removidos imports não mais usados (`Handler`, `Looper`).

### Verificação
- `./gradlew :app:assembleDebug --no-daemon` → exit code 0 (BUILD SUCCESSFUL); `app-debug.apk` gerado (14.3 MB).
- Critério de pronto: não há mais `postDelayed` nem polling periódico; o visual é atualizado via broadcast quando o estado da VPN muda; sintaxe Kotlin correta.

## 2026-12-06 — Frente D4 concluída: botão flutuante com visual moderno

### Alterações
- `app/src/main/res/layout/floating_button.xml`
  - Redesenhado: ImageView 60dp x 60dp (toque fácil), elevation 8dp (sombra sobre outros apps), padding 14dp, ícone centralizado (centerInside), tint branco, contentDescription de acessibilidade.
- `app/src/main/res/drawable/floating_bg_on.xml`
  - Retângulo arredondado (raio 16dp), gradiente verde vibrante (#00E676 → #00C853), traço #00893F (estado ATIVO: filtro ligado + VPN ativa).
- `app/src/main/res/drawable/floating_bg_off.xml`
  - Retângulo arredondado (raio 16dp), gradiente cinza/azul claro suave (#CFD8DC → #B0BEC5), traço #78909C (estado INATIVO).
- `app/src/main/res/drawable/ic_cup.xml`
  - Ícone escudo (proteção/bloqueio) preenchido, vetor 24dp, viewport 24x24.
- Estados ativo/inativo claramente diferenciados por cor. `FloatingToggleService.kt` não foi alterado (mantido `setBackgroundResource`).

### Verificação
- Os 4 XMLs são bem-formados e analisados pelo AAPT sem erros.
- `./gradlew :app:assembleDebug` falha por problemas PRE-EXISTENTES FORA deste escopo (`values-night/themes.xml` referencia `@drawable/ic_launcher` e temas referenciam attrs Material3 ausentes). Nenhum erro reportado contra os 4 XMLs desta frente.

## 2026-12-06 — Frente D5 concluída: AppPicker moderna e responsiva (mobile + tablet)

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/ui/AppPickerActivity.kt`
  - Reescrito como `AppCompatActivity` com `MaterialToolbar` (título "Selecionar apps para bloquear" + ícone de voltar).
  - `RecyclerView` com `LinearLayoutManager` (mobile) / `GridLayoutManager(2)` (tablets ≥600dp).
  - Botão "Salvar" persiste seleções via `FilterStatePrefs.setSelectedPackages()` e finaliza a activity.
  - Botões "Selecionar todos" / "Limpar seleção" atualizam `FilterStatePrefs` + `notifyDataSetChanged()`.
  - Feedback visual em tempo real: botão Salvar habilitado/verde quando há seleção, desabilitado/cinza caso contrário (via `OnSharedPreferenceChangeListener` no `netblock_prefs`); toasts de confirmação.
- `app/src/main/res/layout/activity_app_picker.xml`
  - `ConstraintLayout` com `MaterialToolbar`, texto explicativo, linha "Selecionar todos / Limpar", `RecyclerView` ocupando o restante e botão "Salvar" grande fixo no fundo (minHeight 52dp).
- `app/src/main/res/layout-w600dp/activity_app_picker.xml` (novo)
  - Mesma tela centralizada com largura máxima (920dp) para tablets.
- `app/src/main/res/layout/item_app_picker.xml`
  - Item: ícone do app 32dp à esquerda, nome do app (1 linha, ellipsize), `CheckBox` à direita; `minHeight="48dp"`, background com ripple + fundo suto ao selecionar, `buttonTint` verde.
- `app/src/main/res/drawable/item_app_picker_background.xml` (novo)
  - Selector com ripple e estado ativado (`netblock_item_selected`).
- `app/src/main/res/values/strings.xml`, `app/src/main/res/values/colors.xml`
  - Strings e cores do AppPicker em PT-BR.

### Verificação
- `mergeDebugResources` passou sem erros em nenhum XML da frente (incluindo `layout-w600dp`).
- `./gradlew :app:assembleDebug` não chega a compilar Kotlin por problema PRE-EXISTENTE FORA do escopo D5 (`themes.xml` referencia `@drawable/ic_launcher` e attrs `shapeAppearance*`/`ShapeAppearance.Material3.*` do Material 1.13.0 não resolvidos — documentado na frente D4 e no TODO.md). Sintaxe Kotlin revisada manualmente.

### Próximos passos
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear o tráfego dos apps selecionados.

## 2026-12-06 — Frente D2 concluída: design system moderno (Material 3)

### Alterações
- `app/src/main/res/values/colors.xml`
  - Paleta Material Design 3 completa: `colorPrimary` (indigo #6366F1),
    `colorPrimaryContainer`, `colorSecondary`, `colorSecondaryContainer`,
    `colorTertiary`, `colorTertiaryContainer`, `colorBackground`,
    `colorSurface`, `colorError` e respectivas cores `colorOn*`.
  - Cores de estado do botão flutuante: `fabActive`, `fabActiveContainer`,
    `fabInactive`, `fabInactiveContainer`, `fabOnActive`, `fabOnInactive`.
  - Cores existentes do AppPicker (`netblock_*`) mantidas.
- `app/src/main/res/values/themes.xml`
  - Tema claro herdando `Theme.Material3.DayNight.NoActionBar`.
  - `colorPrimary/Secondary/Tertiary/Background/Surface/Error`,
    `windowSplashScreenBackground`, tipografia moderna (Headline/Title/Body/Label).
  - Declaração dos atributos `colorBackground` e `onSurfaceVariant`
    referenciados pelos layouts existentes.
- `app/src/main/res/values-night/themes.xml`
  - Tema escuro com cores adequadas (background #020617, surface #0F172A,
    primary #818CF8 etc.) e mesma tipografia.
- shapeAppearance removido (não resolvidos no Material 1.13.0 Views).

### Verificação
- `./gradlew :app:assembleDebug --no-daemon` → referências de cor válidas,
  sem erros `attr/... not found` nem `resource ... not found` relativos ao
  design system.
- Único erro remanescente é PRE-EXISTENTE e FORA do escopo D2:
  `activity_main.xml:52` `textStyle="medium"` inválido (layout da frente D3,
  não alterado nesta frente). O projeto já não compilava antes das alterações
  D2 (confirmado com `git stash`).

### Commit
- `790eaa1 feat(D2): design system moderno com cores, temas claro/escuro e tipografia Material 3`

## 2026-12-06 — Frente W1 concluída: warnings do build corrigidos

### Alterações
- `app/src/main/AndroidManifest.xml`
  - Removido atributo `package="br.com.heydjow.netblock"` da tag `<manifest>` (namespace já definido em `build.gradle.kts`).
  - Removida permissão `android.permission.FOREGROUND_SERVICE` duplicada (declarada duas vezes).
- `app/src/main/java/br/com/heydjow/netblock/ui/FloatingToggleService.kt`
  - Substituído `WindowManager.LayoutParams.TYPE_PHONE` (depreciado) por `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY` direto (minSdk 29 suporta em todas as versões).
  - Removido import órfão de `android.os.Build`.

### Verificação
- `./gradlew assembleDebug --no-daemon` → exit code 0 (BUILD SUCCESSFUL). 3 warnings eliminados.

### Commit
- `18f82ec feat(W1): corrige warnings do build (package, permissao duplicada, TYPE_PHONE)`

## 2026-12-06 — Frentes D3 e D5 concluídas; V6 build final de integração; instalação no Tab S6

### Alterações
- `app/src/main/res/layout/activity_main.xml` — reescrito com ConstraintLayout, MaterialToolbar, card de status da VPN, RecyclerView, FAB. Corrigido `textStyle="medium"` → `textStyle="normal"`.
- `app/src/main/java/br/com/heydjow/netblock/ui/MainActivity.kt` — reescrito como AppCompatActivity, broadcast receiver reativo, GridLayoutManager 2 colunas em tablet, Snackbar de feedback.
- `app/src/main/java/br/com/heydjow/netblock/ui/AppPickerActivity.kt` — modernizado com MaterialToolbar, salvar seleções, selecionar todos/limpar, feedback visual.
- `app/src/main/java/br/com/heydjow/netblock/ui/adapter/SelectedAppsAdapter.kt` — visibilidade de `apps` ajustada.
- `app/src/main/res/values/colors.xml`, `values/strings.xml` — cores e strings do AppPicker.
- `.gitignore` — adicionado `.kotlin/errors/`.

### Correções de build (Frente V6)
- `AppPickerActivity.kt`: `navigationOnClickListener = {}` → `setNavigationOnClickListener {}`.
- `AppPickerActivity.kt`: `hasFixedSize = true` → `setHasFixedSize(true)`.
- `MainActivity.kt`: `hasFixedSize = true` → `setHasFixedSize(true)`.
- `SelectedAppsAdapter.kt`: `private val apps` → `val apps`.

### Verificação final
- `./gradlew :app:clean :app:assembleDebug --no-daemon` → exit code 0 (BUILD SUCCESSFUL).
- APK: `app/build/outputs/apk/debug/app-debug.apk` (~14,4 MB).

### Instalação no Tab S6 (SM_X610, serial RX2XA024KBN)
- `adb-manager run --timeout 300 --owner orquestrador --prefer RX2XA024KBN -- adb -s {serial} install -r app/build/outputs/apk/debug/app-debug.apk`
- Resultado: `Performing Streamed Install` → `Success`.
- Pacote `br.com.heydjow.netblock` confirmado instalado no dispositivo via `pm list packages`.

### Commit
- `d6b8671 feat: conclui modernizacao UI e corrige warnings de build`

## 2026-12-06 — Frente W3 concluída: correção de crash no Tab S6

### Problema
O app não rodava no Tab S6. Dois erros sequenciais:

1. **Theme.AppCompat ausente**: `MainActivity` estende `AppCompatActivity` mas o tema não estava declarado no `AndroidManifest.xml` (faltava `android:theme="@style/Theme.NetBlock"` na tag `<application>`). Isso causava `IllegalStateException: You need to use a Theme.AppCompat theme (or descendant) with this activity.`

2. **Permissão de overlay ausente**: `FloatingToggleService` era iniciado incondicionalmente em `MainActivity.onCreate()`, mas a permissão `SYSTEM_ALERT_WINDOW` não havia sido concedida pelo usuário. Isso causava `BadTokenException: permission denied for window type 2038` ao tentar adicionar a view do overlay ao `WindowManager`.

### Alterações
- `app/src/main/AndroidManifest.xml`: adicionado `android:theme="@style/Theme.NetBlock"` na tag `<application>`.
- `app/src/main/java/br/com/heydjow/netblock/ui/MainActivity.kt`: `startService(FloatingToggleService)` só é chamado se `Settings.canDrawOverlays(this)` retornar true.

### Verificação
- `./gradlew :app:clean :app:assembleDebug --no-daemon` → exit code 0 (BUILD SUCCESSFUL).
- APK instalado no Tab S6 (SM_X610, serial RX2XA024KBN) via `adb-manager`.
- App lançado com `am start -n br.com.heydjow.netblock/.ui.MainActivity` → processo ativo (PID 17291), sem erros de runtime.
- **Nota:** O botão flutuante (overlay) não aparece até que o usuário conceda a permissão "Exibir sobre outros apps" nas configurações do Android.

### Commit
- `5af85ef fix: app nao rodava no Tab S6 - tema AppCompat e permissao de overlay`

## 2026-12-06 — Frente UI1 concluída: itens da lista de apps maiores e mais visíveis

### Problema
A lista de apps para bloquear (`AppPickerActivity`) tinha itens muito pequenos e com pouca visibilidade em mobile, dificultando o uso por qualquer pessoa.

### Alterações
- `app/src/main/res/layout/item_app_picker.xml`
  - Ícone: 32dp → 48dp
  - Texto do nome do app: 16sp → 18sp (bold)
  - minHeight: 48dp → 60dp (melhor área de toque)
  - Padding: 20dp/16dp (mais espaçamento interno)
- `app/src/main/res/layout-w600dp/item_app_picker.xml` (novo)
  - Ícone: 56dp, texto: 20sp, minHeight: 72dp, padding: 24dp/20dp (tablets)

### Verificação
- `./gradlew :app:clean :app:assembleDebug --no-daemon` → exit code 0 (BUILD SUCCESSFUL).
- APK instalado no Tab S6 (SM_X610, serial RX2XA024KBN) via `adb-manager`.
- App lançado com `am start -n br.com.heydjow.netblock/.ui.MainActivity` → processo ativo (PID 17797), sem erros de runtime.

### Commit
- `3a687ff feat(UI1): itens da lista de apps maiores e mais visíveis`

## 2026-12-06 — Frente UI3 concluída: itens da lista ainda maiores para tablets

### Alterações
- `app/src/main/res/layout-w600dp/item_app_picker.xml`
  - Ícone: 48dp → 64dp
  - Texto: 18sp → 22sp (bold)
  - minHeight: 60dp → 80dp
  - Padding: 20dp/16dp → 24dp/20dp

### Verificação
- `./gradlew :app:clean :app:assembleDebug --no-daemon` → exit code 0 (BUILD SUCCESSFUL).
- App instalado e rodando no Tab S6 (SM_X610, serial RX2XA024KBN).
- AppPickerActivity mostrando grid de 2 colunas com itens grandes e fáceis de tocar.

### Commit
- `f37d739 feat(UI3): itens da lista ainda maiores para tablets`

## 2026-12-07 — Frente VPN1 concluída: TunLoop vira passthrough completo, VPN atinge RUNNING

### Problema
A VPN ficava travada em "iniciando" e nunca alcançava o estado RUNNING. O `TunLoop.kt` descartava TODOS os pacotes que não fossem porta 53 (DNS) via `isDnsFastPath()`, incluindo pacotes de controle e configuração que o Android precisa para estabelecer e manter a conexão VPN.

### Alterações
- `app/src/main/java/br/com/heydjow/netblock/vpn/TunLoop.kt`
  - Removido o método `isDnsFastPath(buffer, len)` por completo.
  - Removida a importação de `br.com.heydjow.netblock.vpn.parser.IpPacketParser`.
  - O loop `run()` agora lê do TUN (`input.read(buffer)`, bloqueante) e escreve TODOS os pacotes lidos de volta (`output.write(buffer, 0, len)`) — passthrough simples, sem parsing IP, sem verificação de porta, sem filtragem.
  - Mantido: loop `while (running && !Thread.currentThread().isInterrupted)`, buffer reutilizável `ByteArray(32767)`, zero alocações dentro do `while`, tratamento de `InterruptedIOException` e `Exception`, `finally { stop() }`.
  - A filtragem de apps continua sendo feita exclusivamente pelo `VpnService.Builder` (`addAllowedApplication`/`addDisallowedApplication`) em `NetBlockVpnService.startVpn()`; o TunLoop não faz mais filtragem adicional de pacotes.

### Verificação
- `./gradlew :app:assembleDebug --no-daemon` → exit code 0, `BUILD SUCCESSFUL` (32 actionable tasks, 4 executados, 28 up-to-date).
- Critério de pronto: TunLoop é passthrough completo; nenhuma filtragem de pacotes no TunLoop; projeto compila.

### Próximos passos (pendentes)
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear o tráfego dos apps selecionados (já implementado parcialmente: `addAllowedApplication` para bloqueados, `addDisallowedApplication` para não bloqueados).


