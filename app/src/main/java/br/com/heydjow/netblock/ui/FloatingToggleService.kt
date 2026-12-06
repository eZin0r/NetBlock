package br.com.heydjow.netblock.ui

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.*
import android.view.accessibility.AccessibilityEvent
import br.com.heydjow.netblock.R
import br.com.heydjow.netblock.data.FilterStatePrefs
import br.com.heydjow.netblock.data.FloatingPrefs
import br.com.heydjow.netblock.vpn.NetBlockVpnService
import br.com.heydjow.netblock.vpn.VpnState
import kotlin.math.abs

class FloatingToggleService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var button: View
    private lateinit var params: WindowManager.LayoutParams

    private var startX = 0
    private var startY = 0
    private var touchX = 0f
    private var touchY = 0f

    /** Receiver reativo: atualiza o visual do botão quando o estado da VPN muda. */
    private val vpnStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateState()
        }
    }

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val (savedX, savedY) = FloatingPrefs.load(this)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = savedX
        params.y = savedY

        button = LayoutInflater.from(this)
            .inflate(R.layout.floating_button, null)

        setupTouch()

        windowManager.addView(button, params)

        // Estado inicial do botão + registro do receiver reativo (sem polling).
        updateState()
        registerReceiver(
            vpnStateReceiver,
            IntentFilter(NetBlockVpnService.ACTION_VPN_STATE),
            Context.RECEIVER_EXPORTED
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Serviço de acessibilidade conectado pelo sistema.
        // O overlay já foi criado em onCreate(); este ponto pode ser usado
        // para recriar/reajustar o botão quando a acessibilidade for ativada.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Não utilizado neste serviço: o overlay flutuante é mantido
        // independentemente dos eventos de acessibilidade.
    }

    override fun onInterrupt() {
        // Chamado quando o serviço de acessibilidade é desligado pelo sistema.
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTouch() {
        button.setOnTouchListener { _, event ->
            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(button, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    FloatingPrefs.save(this, params.x, params.y)

                    val dx = abs(event.rawX - touchX)
                    val dy = abs(event.rawY - touchY)

                    // Clique curto (não arrasto)
                    if (dx < 10 && dy < 10) {
                        Log.e("NetBlock", "Clique curto")
                        if (NetBlockVpnService.state == NetBlockVpnService.VpnState.STOPPED) {
                            Log.e("NetBlock", "inicia")
                            // 🔵 VPN ainda não ativa → inicia
                            NetBlockVpnService.start(this)
                        } else {
                            Log.e("NetBlock", "reinicia")
                            // 🔘 VPN ativa → toggle filtro
                            FilterStatePrefs.toggle(this)
                            NetBlockVpnService.restart(applicationContext)
                        }

                        updateState()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun updateState() {
        /*button.alpha =
            if (FilterStatePrefs.isEnabled(this) && VpnState.isVpnActive())
                1f
            else
                0.4f*/
        //button.alpha = 1f
        button.setBackgroundResource(
            if (FilterStatePrefs.isEnabled(this) && VpnState.isVpnActive())
                R.drawable.floating_bg_on
            else
                R.drawable.floating_bg_off
        )
    }

    override fun onDestroy() {
        // Desregistra o receiver antes de destruir a view.
        try {
            unregisterReceiver(vpnStateReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver já não estava registrado.
        }
        if (::button.isInitialized) {
            windowManager.removeView(button)
        }
        super.onDestroy()
    }
}
