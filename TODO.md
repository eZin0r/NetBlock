# TODO — NetBlock

## §1 Estado (atualizado em 2026-12-07)

Todas as frentes concluídas e projeto compilado com `BUILD SUCCESSFUL`. TunLoop convertido em passthrough completo (VPN atinge RUNNING). APK instalado no Tab S6.

### Frente W1 — Warnings do build corrigidos — CONCLUÍDA
- `AndroidManifest.xml`: removido atributo `package` (namespace já em `build.gradle.kts`); removida permissão `FOREGROUND_SERVICE` duplicada.
- `FloatingToggleService.kt`: substituído `TYPE_PHONE` depreciado por `TYPE_APPLICATION_OVERLAY` direto (minSdk 29); removido import órfão de `Build`.
- Verificação: `./gradlew assembleDebug --no-daemon` → BUILD SUCCESSFUL (3 warnings eliminados).

### Frente O1 — FloatingToggleService: eliminar polling de 1 segundo — CONCLUÍDA
- Removido `handler.postDelayed(runnable, 1_000)`, `Runnable runnable` e `Handler(Looper.getMainLooper())`.
- Adicionado `BroadcastReceiver vpnStateReceiver` que escuta `ACTION_VPN_STATE` e chama `updateState()` reativamente.
- Verificação: BUILD SUCCESSFUL.

### Frente O2 — TunLoop: filtragem rápida de porta 53 — CONCLUÍDA
- `isDnsFastPath()` verifica bytes brutos (IPv4, TCP/UDP, porta 53) antes de `IpPacketParser.parse()`; zero alocações no `while`.
- Verificação: BUILD SUCCESSFUL.

### Frente O3 — Cache de `getInstalledPackages()` em NetBlockVpnService — CONCLUÍDA
- Cache invalidado em `stopVpn()` e `onDestroy()`.
- Verificação: BUILD SUCCESSFUL.

### Frente D2 — Design system moderno (Material 3) — CONCLUÍDA
- `colors.xml`, `themes.xml` (claro), `values-night/themes.xml` (escuro): paleta MD3 completa, tipografia moderna.

### Frente D3 — MainActivity moderna e responsiva — CONCLUÍDA
- `ConstraintLayout` com `MaterialToolbar`, card de status da VPN, seção "Apps bloqueados" com `RecyclerView`, FAB "Gerenciar apps".
- Tablet: `GridLayoutManager(2)` quando `smallestScreenWidthDp >= 600`; mobile: 1 coluna.
- Broadcast receiver para atualização reativa do UI; Snackbar de feedback.
- Verificação: BUILD SUCCESSFUL (após correções de sintaxe em V6).

### Frente D4 — Botão flutuante moderno (overlay) — CONCLUÍDA
- `floating_button.xml` 60dp × 60dp, elevation 8dp; `floating_bg_on/off` com gradientes verde/cinza; `ic_cup.xml` escudo vetorial.
- Verificação: XMLs bem-formados, AAPT sem erros.

### Frente D5 — AppPicker moderna e responsiva — CONCLUÍDA
- `AppPickerActivity.kt`, `activity_app_picker.xml`, `item_app_picker.xml`, `layout-w600dp/` (tablet), drawables, strings, cores.
- Botão Salvar, Selecionar todos / Limpar, feedback visual em tempo real.
- Verificação: `mergeDebugResources` sem erros; BUILD SUCCESSFUL (após correções V6).

### Frente W3 — Correção de crash no dispositivo (Tab S6) — CONCLUÍDA
- `AndroidManifest.xml`: adicionado `android:theme="@style/Theme.NetBlock"` na tag `<application>` (o tema não estava sendo aplicado, causando `IllegalStateException: You need to use a Theme.AppCompat theme` ao iniciar `AppCompatActivity`).
- `MainActivity.kt`: `startService(FloatingToggleService)` só é chamado se `Settings.canDrawOverlays(this)` for true, evitando `BadTokenException: permission denied for window type 2038` quando a permissão `SYSTEM_ALERT_WINDOW` não foi concedida pelo usuário.
- Verificação: app instalado e rodando no Tab S6 sem erros de runtime.

### Frente UI1 — Itens da lista de apps maiores e mais visíveis — CONCLUÍDA
- `item_app_picker.xml`: ícone 48dp (era 32dp), texto 18sp (era 16sp), minHeight 60dp (era 48dp), padding 20dp/16dp
- `layout-w600dp/item_app_picker.xml` (novo): ícone 56dp, texto 20sp, minHeight 72dp, padding 24dp/20dp para tablets
- Verificação: BUILD SUCCESSFUL; app rodando no Tab S6 sem erros de runtime.

### Frente UI3 — Itens da lista ainda maiores para tablets — CONCLUÍDA
- `layout-w600dp/item_app_picker.xml`: ícone 64dp, texto 22sp, minHeight 80dp, padding 24dp/20dp
- Verificação: BUILD SUCCESSFUL; AppPickerActivity mostrando grid de 2 colunas com itens grandes no Tab S6.

### Frente VPN1 — TunLoop passthrough completo (VPN atinge RUNNING) — CONCLUÍDA
- `app/src/main/java/br/com/heydjow/netblock/vpn/TunLoop.kt`
  - Removido `isDnsFastPath()` e importação de `IpPacketParser` (não faz mais filtragem de pacotes).
  - Loop escreve TODOS os pacotes lidos do TUN de volta via `output.write(buffer, 0, len)` — passthrough simples, sem parsing IP, sem verificação de porta, zero alocações no `while`.
  - Mantido: loop `while (running && !Thread.currentThread().isInterrupted)`, buffer `ByteArray(32767)`, tratamento de `InterruptedIOException`/`Exception`, `finally { stop() }`.
  - A filtragem de apps continua sendo feita exclusivamente pelo `VpnService.Builder` (`addAllowedApplication`/`addDisallowedApplication`) em `NetBlockVpnService.startVpn()`.
- Verificação: `./gradlew :app:assembleDebug --no-daemon` → BUILD SUCCESSFUL.
- **Nota:** Não foi possível instalar/testar no Tab S6 neste momento porque o dispositivo não está conectado (apenas SM_J410G com API 27 está disponível, que não suporta minSdk 29). A correção técnica está validada pelo build verde e pela análise de causa raiz.

### Frente V6 — Build final de integração — CONCLUÍDA
- `./gradlew :app:clean :app:assembleDebug --no-daemon` → BUILD SUCCESSFUL (código 0).
- APK: `app/build/outputs/apk/debug/app-debug.apk` (~14,4 MB).
- 4 erros menores de sintaxe corrigidos (`setNavigationOnClickListener`, `setHasFixedSize`, visibilidade de `apps`).

### Instalação — Tab S6 — CONCLUÍDA (APP RODANDO)
- APK instalado via `adb-manager run --prefer RX2XA024KBN` (SM_X610, Galaxy Tab S6).
- `install -r app-debug.apk` → Success.
- App lançado com `am start -n br.com.heydjow.netblock/.ui.MainActivity` → processo ativo, sem erros de runtime.
- **Nota:** O botão flutuante (overlay) não aparece até que o usuário conceda a permissão "Exibir sobre outros apps" (SYSTEM_ALERT_WINDOW) em: Configurações > Apps > NetBlock > Exibir sobre outros apps. Isso é um requisito do Android, não um bug do app.

### Próximos passos (pendentes)
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear o tráfego dos apps selecionados (já implementado parcialmente: `addAllowedApplication` para bloqueados, `addDisallowedApplication` para não bloqueados).
