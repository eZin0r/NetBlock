# TODO — NetBlock

## §1 Estado (atualizado em 2026-12-03)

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

### Próximos passos (pendentes)
- Usar as seleções salvas em `FilterStatePrefs` no `NetBlockVpnService` para bloquear/tráfego dos apps selecionados.
