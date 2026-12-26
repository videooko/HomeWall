package com.homewall.kiosk.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.homewall.kiosk.R
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.core.DeviceTelemetry
import com.homewall.kiosk.core.HaKioskInjector
import com.homewall.kiosk.core.KioskBus
import com.homewall.kiosk.core.KioskState
import com.homewall.kiosk.core.ScreenPowerController
import com.homewall.kiosk.databinding.ActivityMainBinding
import com.homewall.kiosk.service.KioskForegroundService
import kotlin.math.abs

class MainActivity : AppCompatActivity(), KioskBus.UiActions {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: KioskPreferences
    private lateinit var powerController: ScreenPowerController

    private val handler = Handler(Looper.getMainLooper())
    private var tapCount = 0
    private var lastTapMs = 0L
    private var swipeStartX = 0f
    private var swipeStartY = 0f
    private var loadFailed = false
    private var networkCallbackRegistered = false
    private var lastAutoReloadAt = 0L

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            handler.post {
                if (prefs.autoReloadOnReconnect && (loadFailed || binding.errorOverlay.visibility == View.VISIBLE)) {
                    loadStartUrl()
                }
            }
        }
    }

    private val legacyNetReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (prefs.autoReloadOnReconnect && isOnline() && loadFailed) {
                loadStartUrl()
            }
        }
    }

    private val idleTicker = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            val idleSec = (now - KioskState.lastInteractionTimestamp) / 1000L

            if (!prefs.keepScreenOn) {
                val offSec = prefs.timeToScreenOffSec
                val saverSec = prefs.timeToScreensaverSec
                if (offSec > 0 && idleSec >= offSec && KioskState.screenOn) {
                    screenOff()
                } else if (saverSec > 0 && idleSec >= saverSec && KioskState.screenOn && !KioskState.isInScreensaver) {
                    startScreensaver()
                }
            }

            val autoReloadMin = prefs.autoReloadIdleMinutes
            if (autoReloadMin > 0 && (now - lastAutoReloadAt) >= autoReloadMin * 60_000L && prefs.startUrl.isNotBlank()) {
                lastAutoReloadAt = now
                reloadPage()
            }

            updateBatteryBadge()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureShowOverLockScreen(dismissKeyguard = true)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = KioskPreferences(this)
        powerController = ScreenPowerController(this)
        KioskBus.ui = this
        KioskState.foregroundApp = packageName
        KioskState.touch()
        lastAutoReloadAt = System.currentTimeMillis()

        requestNotificationPermissionIfNeeded()
        KioskForegroundService.ensureStarted(this)

        setupWebView()
        setupOverlaysAndGestures()
        registerNetworkWatch()
        applySettings()

        if (prefs.startUrl.isBlank()) {
            showWelcome()
        } else {
            loadUrl(prefs.startUrl)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        configureShowOverLockScreen(dismissKeyguard = true)
        applyFullscreen()
    }

    override fun onResume() {
        super.onResume()
        KioskBus.ui = this
        KioskState.foregroundApp = packageName
        DeviceTelemetry.refreshBatteryNow(this)
        updateBatteryBadge()
        applyFullscreen()
        handler.removeCallbacks(idleTicker)
        handler.postDelayed(idleTicker, 1000L)
        if (prefs.startUrl.isBlank()) {
            showWelcome()
        }
    }

    override fun onPause() {
        handler.removeCallbacks(idleTicker)
        try { CookieManager.getInstance().flush() } catch (_: Exception) {}
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacks(idleTicker)
        unregisterNetworkWatch()
        if (KioskBus.ui === this) KioskBus.ui = null
        binding.webView.destroy()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyFullscreen()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (prefs.kioskMode || KioskState.kioskLocked) {
            // Swallow back button in kiosk mode
            return
        }
        if (binding.webView.canGoBack()) {
            binding.webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        KioskState.touch()
        if (ev.action == MotionEvent.ACTION_DOWN) {
            swipeStartX = ev.rawX
            swipeStartY = ev.rawY
        } else if (ev.action == MotionEvent.ACTION_MOVE) {
            val dx = ev.rawX - swipeStartX
            val dy = abs(ev.rawY - swipeStartY)
            if (swipeStartX < 40f && dx > 140f && dy < 120f) {
                swipeStartX = 9999f
                promptSettingsWithPin()
                return true
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val ws = binding.webView.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.databaseEnabled = true
        ws.useWideViewPort = true
        ws.loadWithOverviewMode = true
        ws.mediaPlaybackRequiresUserGesture = false
        ws.cacheMode = WebSettings.LOAD_DEFAULT
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        ws.setSupportZoom(false)
        ws.builtInZoomControls = false

        try { CookieManager.getInstance().setAcceptCookie(true) } catch (_: Exception) {}
        binding.webView.webChromeClient = WebChromeClient()
        binding.webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                loadFailed = false
                if (!url.isNullOrBlank()) {
                    KioskState.currentPage = url
                }
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) {
                    KioskState.currentPage = url
                }
                injectHaKioskStyle()
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                if (!url.isNullOrBlank() && KioskState.currentPage != url) {
                    KioskState.currentPage = url
                    KioskBus.service?.publishStateNow()
                }
                injectHaKioskStyle()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (!loadFailed) {
                    binding.errorOverlay.visibility = View.GONE
                    binding.welcomeOverlay.visibility = View.GONE
                }
                if (!url.isNullOrBlank()) {
                    KioskState.currentPage = url
                    KioskBus.service?.publishStateNow()
                }
                injectHaKioskStyle()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    loadFailed = true
                    showErrorOverlay(request.url?.toString() ?: prefs.startUrl)
                }
            }
        }
    }

    private fun setupOverlaysAndGestures() {
        binding.btnWelcomeSettings.setOnClickListener { openSettings() }
        binding.btnRetry.setOnClickListener { loadStartUrl() }
        binding.btnErrorSettings.setOnClickListener { promptSettingsWithPin() }

        binding.screensaverOverlay.setOnClickListener {
            screenOn()
        }

        binding.secretCornerTapZone.setOnClickListener {
            val now = System.currentTimeMillis()
            if (now - lastTapMs > 1800L) tapCount = 0
            lastTapMs = now
            tapCount++
            if (tapCount >= 7) {
                tapCount = 0
                promptSettingsWithPin()
            }
        }
    }

    private fun promptSettingsWithPin() {
        if (!prefs.kioskMode && !KioskState.kioskLocked) {
            openSettings()
            return
        }
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.pin_dialog_title)
            .setView(input)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok) { _, _ ->
                if (input.text.toString() == prefs.kioskPin) {
                    openSettings()
                } else {
                    Toast.makeText(this, R.string.pin_wrong, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    private fun showWelcome() {
        binding.welcomeOverlay.visibility = View.VISIBLE
        binding.errorOverlay.visibility = View.GONE
        val ip = DeviceTelemetry.getLocalIpv4()
        binding.tvWelcomeAdminUrl.text = getString(R.string.status_web_admin, ip, prefs.remoteAdminPort)
    }

    private fun showErrorOverlay(url: String) {
        binding.tvErrorDesc.text = getString(R.string.error_load_desc, url)
        binding.errorOverlay.visibility = View.VISIBLE
    }

    private fun applyFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { ctrl ->
                ctrl.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                ctrl.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    private fun setWindowBrightness(level0To255: Int) {
        KioskState.suppressMotionFor(2500L)
        val lp = window.attributes
        lp.screenBrightness = (level0To255.coerceIn(0, 255) / 255f).coerceAtLeast(0.01f)
        window.attributes = lp
        powerController.setSystemBrightness(level0To255)
    }

    private fun registerNetworkWatch() {
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, networkCallback)
            networkCallbackRegistered = true
        } catch (_: Exception) {
            @Suppress("DEPRECATION")
            registerReceiver(legacyNetReceiver, IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION))
        }
    }

    private fun unregisterNetworkWatch() {
        if (networkCallbackRegistered) {
            try {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                cm.unregisterNetworkCallback(networkCallback)
            } catch (_: Exception) {
            }
            networkCallbackRegistered = false
        } else {
            try {
                unregisterReceiver(legacyNetReceiver)
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            cm.activeNetworkInfo?.isConnected == true
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    // ---- KioskBus.UiActions ----

    override fun loadUrl(url: String) {
        handler.post {
            loadFailed = false
            binding.welcomeOverlay.visibility = View.GONE
            binding.errorOverlay.visibility = View.GONE
            binding.webView.loadUrl(url)
            KioskState.currentPage = url
        }
    }

    override fun loadStartUrl() {
        val url = prefs.startUrl
        if (url.isBlank()) {
            handler.post { showWelcome() }
        } else {
            loadUrl(url)
        }
    }

    override fun reloadPage() {
        handler.post {
            loadFailed = false
            binding.errorOverlay.visibility = View.GONE
            binding.webView.reload()
        }
    }

    override fun clearCache() {
        handler.post {
            binding.webView.clearCache(true)
            binding.webView.reload()
        }
    }

    @Suppress("DEPRECATION")
    private fun configureShowOverLockScreen(dismissKeyguard: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            if (dismissKeyguard) {
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                km?.requestDismissKeyguard(this, null)
            }
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                or WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }

    override fun screenOn() {
        handler.post {
            configureShowOverLockScreen(dismissKeyguard = true)
            powerController.wakeScreen()
            KioskState.screenOn = true
            KioskState.isInScreensaver = false
            KioskState.touch()
            binding.screensaverOverlay.visibility = View.GONE
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            setWindowBrightness(prefs.screenBrightness)
            applyFullscreen()
        }
    }

    override fun screenOff() {
        handler.post {
            KioskState.suppressMotionFor(5000L)
            KioskState.screenOn = false
            KioskState.isInScreensaver = false
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            binding.screensaverClockContainer.visibility = View.GONE
            binding.screensaverOverlay.visibility = View.VISIBLE
            setWindowBrightness(0)
            powerController.lockScreenIfAdmin()
        }
    }

    override fun startScreensaver() {
        handler.post {
            KioskState.suppressMotionFor(5000L)
            KioskState.isInScreensaver = true
            binding.screensaverClockContainer.visibility =
                if (prefs.screensaverShowClock) View.VISIBLE else View.GONE
            binding.screensaverOverlay.visibility = View.VISIBLE
            setWindowBrightness(prefs.screensaverBrightness)
        }
    }

    override fun stopScreensaver() {
        handler.post {
            KioskState.isInScreensaver = false
            KioskState.touch()
            binding.screensaverOverlay.visibility = View.GONE
            setWindowBrightness(prefs.screenBrightness)
        }
    }

    override fun setBrightness(level: Int) {
        handler.post { setWindowBrightness(level) }
    }

    override fun restartApp() {
        handler.post {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(intent)
            finish()
        }
    }

    override fun toForeground() {
        handler.post {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    override fun toBackground() {
        handler.post { moveTaskToBack(true) }
    }

    override fun setKioskLocked(locked: Boolean) {
        handler.post {
            KioskState.kioskLocked = locked
            applyFullscreen()
        }
    }

    override fun setMaintenanceMode(enabled: Boolean) {
        handler.post {
            KioskState.maintenanceMode = enabled
            binding.maintenanceOverlay.visibility = if (enabled) View.VISIBLE else View.GONE
        }
    }

    private fun injectHaKioskStyle() {
        handler.post {
            try {
                val script = HaKioskInjector.buildInjectionScript(prefs.hideHaHeader)
                binding.webView.evaluateJavascript(script, null)
            } catch (_: Exception) {
            }
        }
    }

    private fun updateBatteryBadge() {
        if (!prefs.showBatteryOverlay) {
            binding.tvBatteryBadge.visibility = View.GONE
            return
        }
        val level = KioskState.batteryLevel
        val plugged = KioskState.batteryPlugged
        val gravity = when (prefs.batteryOverlayPosition) {
            "top_center" -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            "bottom_right" -> Gravity.BOTTOM or Gravity.END
            "bottom_left" -> Gravity.BOTTOM or Gravity.START
            else -> Gravity.TOP or Gravity.END
        }
        val lp = binding.tvBatteryBadge.layoutParams as? FrameLayout.LayoutParams
        if (lp != null && lp.gravity != gravity) {
            lp.gravity = gravity
            binding.tvBatteryBadge.layoutParams = lp
        }
        binding.tvBatteryBadge.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            prefs.batteryOverlaySizeSp.toFloat()
        )
        binding.tvBatteryBadge.text = if (plugged) "⚡$level%" else "$level%"
        val color = when {
            plugged || level > 40 -> 0xFF69F0AE.toInt()
            level > 20 -> 0xFFFFB74D.toInt()
            else -> 0xFFFF5252.toInt()
        }
        binding.tvBatteryBadge.setTextColor(color)
        binding.tvBatteryBadge.visibility = View.VISIBLE
    }

    override fun applySettings() {
        handler.post {
            KioskState.kioskLocked = prefs.kioskMode
            if (prefs.keepScreenOn || KioskState.screenOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            setWindowBrightness(if (KioskState.isInScreensaver) prefs.screensaverBrightness else prefs.screenBrightness)
            applyFullscreen()
            injectHaKioskStyle()
            updateBatteryBadge()
        }
    }
}
