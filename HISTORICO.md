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
