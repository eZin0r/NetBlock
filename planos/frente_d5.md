# Plano — Frente D5: Tela de seleção de apps (AppPicker)

## Objetivo
Modernizar a tela AppPickerActivity para ser intuitiva, responsiva (mobile + tablet) e com feedback visual claro, mantendo-se nos 3 arquivos exclusivos da frente:
- app/src/main/java/br/com/heydjow/netblock/ui/AppPickerActivity.kt
- app/src/main/res/layout/activity_app_picker.xml
- app/src/main/res/layout/item_app_picker.xml

## Alterações previstas

1. **strings.xml** — adicionar strings PT-BR (título, subtítulo, salvar, voltar, selecionar todos, limpar, toasts).
2. **colors.xml** — adicionar cores (primária, container, item selecionado).
3. **drawable/item_app_picker_background.xml** — selector com ripple + fundo sutil quando ativado (selecionado).
4. **activity_app_picker.xml** — ConstraintLayout com MaterialToolbar (título + voltar), texto explicativo, linha "Selecionar todos / Limpar", RecyclerView ocupando o restante e botão "Salvar" grande fixo no fundo. Tablet (values-w600dp): conteúdo centralizado com largura máxima.
5. **item_app_picker.xml** — item horizontal: ícone 32dp à esquerda, nome do app (1 linha, ellipsize), checkbox à direita, minHeight 48dp, background ripple + estado ativado.
6. **AppPickerActivity.kt** — AppCompatActivity com Toolbar, RecyclerView (Linear mobile / Grid 2 colunas tablet), botão Salvar que persiste via FilterStatePrefs.setSelectedPackages() e finaliza, botões Selecionar todos / Limpar que atualizam FilterStatePrefs + notifyDataSetChanged, feedback visual (botão Salvar habilitado/cor conforme seleção via OnSharedPreferenceChangeListener + toasts).

## Critério de pronto
- XML válido e compila
- AppPickerActivity.kt compila (Kotlin correto)
- Seleção de apps intuitiva e funcional
