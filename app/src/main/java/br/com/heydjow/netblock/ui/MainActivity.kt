package br.com.heydjow.netblock.ui

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import br.com.heydjow.netblock.R
import br.com.heydjow.netblock.data.FilterStatePrefs
import br.com.heydjow.netblock.model.SelectedApp
import br.com.heydjow.netblock.ui.adapter.SelectedAppsAdapter
import br.com.heydjow.netblock.vpn.NetBlockVpnService
import br.com.heydjow.netblock.vpn.NetBlockVpnService.VpnState

class MainActivity : AppCompatActivity() {

    private lateinit var topAppBar: MaterialToolbar
    private lateinit var btnVpn: Button
    private lateinit var fabManageApps: FloatingActionButton
    private lateinit var tvVpnStatus: android.widget.TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmpty: android.widget.TextView

    private var vpnState = VpnState.STOPPED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        topAppBar = findViewById(R.id.topAppBar)
        btnVpn = findViewById(R.id.btnVpn)
        fabManageApps = findViewById(R.id.fabManageApps)
        tvVpnStatus = findViewById(R.id.tvVpnStatus)
        recyclerView = findViewById(R.id.recyclerView)
        tvEmpty = findViewById(R.id.tvBlockedAppsEmpty)

        setupRecyclerView()

        btnVpn.setOnClickListener { toggleVpn() }

        fabManageApps.setOnClickListener {
            startActivity(Intent(this, AppPickerActivity::class.java))
        }

        // Overlay permission (SYSTEM_ALERT_WINDOW)
        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:$packageName")
                )
            )
        }

        // Notifications permission (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        // Verifica se o serviço de acessibilidade (overlay FAB) está habilitado.
        // AccessibilityService NÃO é iniciado com startService() — o usuário deve habilitar em:
        // Configurações > Acessibilidade > Serviços instalados > NetBlock
        checkAccessibilityServiceEnabled()

        vpnState = NetBlockVpnService.state
        updateVpnUi()
        loadSelectedApps()
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(
            vpnStateReceiver,
            IntentFilter(NetBlockVpnService.ACTION_VPN_STATE),
            Context.RECEIVER_EXPORTED
        )
        // Re-verifica acessibilidade ao voltar (ex.: usuário habilitou nas configurações)
        checkAccessibilityServiceEnabled()
        vpnState = NetBlockVpnService.state
        updateVpnUi()
        loadSelectedApps()
    }

    override fun onPause() {
        unregisterReceiver(vpnStateReceiver)
        super.onPause()
    }

    private fun setupRecyclerView() {
        val spanCount = if (resources.configuration.smallestScreenWidthDp >= 600) 2 else 1
        recyclerView.layoutManager = GridLayoutManager(this, spanCount)
        recyclerView.setHasFixedSize(true)
    }

    private fun toggleVpn() {
        if (vpnState == VpnState.STARTING || vpnState == VpnState.STOPPING) {
            return
        }

        // Só permite ativar VPN se o serviço de acessibilidade (overlay) estiver habilitado
        if (vpnState == VpnState.STOPPED && !checkAccessibilityServiceEnabled()) {
            // Mostra dialog para guiar usuário às configurações de acessibilidade
            AlertDialog.Builder(this)
                .setTitle("Acessibilidade necessária")
                .setMessage("O botão flutuante (overlay) precisa do serviço de acessibilidade ativado.\n\nVá em: Configurações > Acessibilidade > Serviços instalados > NetBlock")
                .setPositiveButton("Abrir Configurações") { _, _ ->
                    openAccessibilitySettings()
                }
                .setNegativeButton("Cancelar", null)
                .show()
            return
        }

        when (vpnState) {
            VpnState.STOPPED -> {
                val intent = VpnService.prepare(this)
                if (intent != null) {
                    startActivityForResult(intent, 100)
                } else {
                    NetBlockVpnService.start(this)
                }
            }
            VpnState.RUNNING -> {
                NetBlockVpnService.stop(this)
            }
            else -> {
                // STARTING / STOPPING → ignora
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == Activity.RESULT_OK) {
            when (vpnState) {
                VpnState.STOPPED -> NetBlockVpnService.start(this)
                VpnState.RUNNING -> NetBlockVpnService.stop(this)
                else -> Unit
            }
        }
    }

    /** Verifica se o serviço de acessibilidade (FloatingToggleService) está habilitado.
     * Se não estiver, mostra dialog guiando o usuário para as configurações de acessibilidade. */
    private fun checkAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""

        val isEnabled = enabledServices.contains("br.com.heydjow.netblock.ui.FloatingToggleService")

        if (!isEnabled) {
            // Serviço não habilitado — mostra aviso e desabilita botão VPN
            btnVpn.isEnabled = false
            btnVpn.alpha = 0.5f
            btnVpn.text = "Ative Acessibilidade"
            showFeedback("Ative o serviço em Acessibilidade para usar o botão flutuante")
        } else {
            btnVpn.isEnabled = true
            btnVpn.alpha = 1f
        }
        return isEnabled
    }

    /** Abre as configurações de acessibilidade para o usuário habilitar o serviço. */
    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun updateVpnUi() {
        val startingOrStopping = vpnState == VpnState.STARTING || vpnState == VpnState.STOPPING

        tvVpnStatus.text = when (vpnState) {
            VpnState.STOPPED -> "Desativado"
            VpnState.STARTING -> "Iniciando…"
            VpnState.RUNNING -> "Ativado"
            VpnState.STOPPING -> "Desativando…"
        }

        btnVpn.text = when (vpnState) {
            VpnState.STOPPED -> "Ativar VPN"
            VpnState.STARTING -> "Iniciando VPN…"
            VpnState.RUNNING -> "Desativar VPN"
            VpnState.STOPPING -> "Desativando VPN…"
        }

        btnVpn.isEnabled = !startingOrStopping

        Log.i("NetBlock", "VPN UI atualizado: $vpnState")
    }

    private fun loadSelectedApps() {
        val pkgs = FilterStatePrefs.getSelectedPackages(applicationContext)
        val pm = packageManager

        val apps = pkgs.mapNotNull {
            try {
                val info = pm.getApplicationInfo(it, 0)
                SelectedApp(it, pm.getApplicationLabel(info).toString())
            } catch (_: Exception) {
                null
            }
        }

        val adapter = recyclerView.adapter as? SelectedAppsAdapter
        if (adapter != null) {
            adapter.apps.clear()
            adapter.apps.addAll(apps)
            adapter.notifyDataSetChanged()
        } else {
            recyclerView.adapter = SelectedAppsAdapter(apps.toMutableList())
        }

        tvEmpty.visibility = if (apps.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showFeedback(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_SHORT)
            .show()
    }

    private val vpnStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val s = intent?.getStringExtra(NetBlockVpnService.EXTRA_STATE)
            vpnState = VpnState.valueOf(s ?: VpnState.STOPPED.name)
            updateVpnUi()

            when (vpnState) {
                VpnState.RUNNING -> showFeedback("VPN ativada — bloqueio ativo")
                VpnState.STOPPED -> showFeedback("VPN desativada")
                else -> Unit
            }

            Log.i("NetBlock", "VPN state atualizado via broadcast: $vpnState")
        }
    }
}
