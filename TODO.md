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

### Próximos passos (pendentes)
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear/tráfego dos apps selecionados.
