package br.com.heydjow.netblock.ui

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import br.com.heydjow.netblock.R
import br.com.heydjow.netblock.data.FilterStatePrefs
import br.com.heydjow.netblock.ui.adapter.AppPickerAdapter

class AppPickerActivity : AppCompatActivity() {

    private companion object {
        private const val PREF_NAME = "netblock_prefs"
        private const val KEY_SELECTED_APPS = "selected_apps"
        private const val TABLET_MIN_WIDTH_DP = 600
    }

    private lateinit var prefs: SharedPreferences
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_SELECTED_APPS) {
            updateSaveButtonState()
        }
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var btnSaveApps: MaterialButton
    private lateinit var btnSelectAll: MaterialButton
    private lateinit var btnClearAll: MaterialButton
    private lateinit var recycler: RecyclerView

    private var apps: List<ApplicationInfo> = emptyList()
    private lateinit var adapter: AppPickerAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_picker)

        prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        btnSaveApps = findViewById(R.id.btnSaveApps)
        btnSelectAll = findViewById(R.id.btnSelectAll)
        btnClearAll = findViewById(R.id.btnClearAll)
        recycler = findViewById(R.id.recyclerApps)

        // Tablet: grid de 2 colunas; mobile: lista simples
        // Usa smallestScreenWidthDp para funcionar corretamente em retrato e paisagem
        val isTablet = resources.configuration.smallestScreenWidthDp >= TABLET_MIN_WIDTH_DP
        recycler.layoutManager = if (isTablet) {
            GridLayoutManager(this, 2)
        } else {
            LinearLayoutManager(this)
        }
        recycler.setHasFixedSize(true)

        // Carrega apps com ícone de launcher (filtra apps sem atividade)
        val pm: PackageManager = packageManager
        apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }

        adapter = AppPickerAdapter(this, apps)
        recycler.adapter = adapter

        btnSaveApps.setOnClickListener { onSaveClicked() }
        btnSelectAll.setOnClickListener { onSelectAllClicked() }
        btnClearAll.setOnClickListener { onClearAllClicked() }

        updateSaveButtonState()
    }

    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        updateSaveButtonState()
    }

    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        super.onStop()
    }

    private fun onSaveClicked() {
        val selected = FilterStatePrefs.getSelectedPackages(this)
        if (selected.isEmpty()) {
            Toast.makeText(this, R.string.app_picker_toast_none, Toast.LENGTH_SHORT).show()
            return
        }
        // Persiste os pacotes selecionados E habilita o filtro
        FilterStatePrefs.setSelectedPackages(this, selected)
        FilterStatePrefs.setEnabled(this, true)
        Toast.makeText(this, getString(R.string.app_picker_toast_saved), Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun onSelectAllClicked() {
        val allPackages = apps.map { it.packageName }.toSet()
        FilterStatePrefs.setSelectedPackages(this, allPackages)
        FilterStatePrefs.setEnabled(this, true)
        adapter.notifyDataSetChanged()
        Toast.makeText(this, R.string.app_picker_toast_selected_all, Toast.LENGTH_SHORT).show()
    }

    private fun onClearAllClicked() {
        FilterStatePrefs.setSelectedPackages(this, emptySet())
        adapter.notifyDataSetChanged()
        Toast.makeText(this, R.string.app_picker_toast_cleared, Toast.LENGTH_SHORT).show()
    }

    /** Ativa/desativa o botão Salvar conforme haja seleções (feedback visual em tempo real). */
    private fun updateSaveButtonState() {
        val hasSelection = FilterStatePrefs.getSelectedPackages(this).isNotEmpty()
        btnSaveApps.isEnabled = hasSelection
        val colorId = if (hasSelection) R.color.netblock_primary else android.R.color.darker_gray
        btnSaveApps.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(this, colorId))
    }
}
