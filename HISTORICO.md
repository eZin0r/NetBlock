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
