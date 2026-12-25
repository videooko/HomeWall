package com.homewall.kiosk.network

import android.content.Context
import android.util.Log
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.core.DeviceTelemetry
import com.homewall.kiosk.core.KioskBus
import com.homewall.kiosk.core.KioskState
import fi.iki.elonen.NanoHTTPD
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * Embedded HTTP server providing:
 * 1. Fully Kiosk compatible REST API (`/?cmd=...&password=...&type=json`) for Home Assistant's official integration.
 * 2. Offline dark-mode Web Admin UI (`GET /`, `/api/status`, `/api/action`, `/api/settings`).
 */
class RemoteAdminServer(
    private val context: Context,
    private val prefs: KioskPreferences,
    port: Int
) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        return try {
            val uri = session.uri ?: "/"
            val params = parseQueryParams(session)

            when {
                uri == "/" && !params.containsKey("cmd") -> {
                    newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", WebAdminHtml.PAGE)
                }
                uri == "/api/status" -> handleApiStatus(session)
                uri == "/api/action" && session.method == Method.POST -> handleApiAction(session)
                uri == "/api/settings" && session.method == Method.POST -> handleApiSettings(session)
                params.containsKey("cmd") -> handleFullyCommand(session, params)
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", errorJson("Not found"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "HTTP handler error", e)
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "application/json",
                errorJson(e.message ?: "Internal error")
            )
        }
    }

    private fun isAuthorized(session: IHTTPSession, params: Map<String, String>): Boolean {
        val expected = prefs.remoteAdminPassword
        if (expected.isEmpty()) return true
        val provided = params["password"]
            ?: session.headers["x-password"]
            ?: session.headers["authorization"]?.removePrefix("Bearer ")?.trim()
            ?: ""
        return provided == expected
    }

    private fun handleApiStatus(session: IHTTPSession): Response {
        if (!isAuthorized(session, emptyMap())) {
            return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "application/json", errorJson("Unauthorized"))
        }
        val info = DeviceTelemetry.buildDeviceInfoJson(DeviceTelemetry.collectSnapshot(context, prefs))
        val body = JSONObject().apply {
            put("info", info)
            put("settings", prefs.toSettingsJson(includeSecrets = false))
        }
        return jsonOk(body)
    }

    private fun handleApiAction(session: IHTTPSession): Response {
        if (!isAuthorized(session, emptyMap())) {
            return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "application/json", errorJson("Unauthorized"))
        }
        val json = readJsonBody(session)
        val cmd = json.optString("cmd", "")
        val res = when (cmd) {
            "screenOn" -> { KioskBus.ui?.screenOn(); okJson("Screen turned on") }
            "screenOff" -> { KioskBus.ui?.screenOff(); okJson("Screen turned off") }
            "startScreensaver" -> { KioskBus.ui?.startScreensaver(); okJson("Screensaver started") }
            "stopScreensaver" -> { KioskBus.ui?.stopScreensaver(); okJson("Screensaver stopped") }
            "loadStartUrl" -> { KioskBus.ui?.loadStartUrl(); okJson("Start URL loaded") }
            "reload" -> { KioskBus.ui?.reloadPage(); okJson("Reloaded") }
            "clearCache" -> { KioskBus.ui?.clearCache(); okJson("Cache cleared") }
            "triggerMotion" -> { KioskBus.service?.triggerMotion(); okJson("Motion triggered") }
            "restartApp" -> { KioskBus.ui?.restartApp(); okJson("Restarting app") }
            "brightness" -> {
                val value = json.optString("value").toIntOrNull() ?: prefs.screenBrightness
                prefs.screenBrightness = value
                KioskBus.ui?.setBrightness(value)
                KioskBus.service?.publishStateNow()
                okJson("Brightness set to $value")
            }
            "loadUrl" -> {
                val url = json.optString("url", "").trim()
                if (url.isNotEmpty()) {
                    KioskBus.ui?.loadUrl(url)
                    okJson("URL loaded")
                } else errorJsonObj("Missing URL")
            }
            "volume" -> {
                val level = json.optString("level").toIntOrNull() ?: 80
                KioskBus.service?.setAudioVolume(level, null)
                okJson("Volume set to $level%")
            }
            "tts" -> {
                val text = json.optString("text", "")
                val locale = json.optString("locale").ifEmpty { null }
                val msg = KioskBus.service?.speak(text, locale, false) ?: "Error: Service unavailable"
                if (msg.startsWith("Error:")) errorJsonObj(msg) else okJson(msg)
            }
            else -> errorJsonObj("Unknown action: $cmd")
        }
        return jsonOk(res)
    }

    private fun handleApiSettings(session: IHTTPSession): Response {
        if (!isAuthorized(session, emptyMap())) {
            return newFixedLengthResponse(Response.Status.UNAUTHORIZED, "application/json", errorJson("Unauthorized"))
        }
        val json = readJsonBody(session)
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            prefs.applySetting(k, json.opt(k)?.toString() ?: "")
        }
        KioskBus.ui?.applySettings()
        KioskBus.service?.reloadConfig()
        KioskBus.service?.publishStateNow()
        return jsonOk(okJson("Settings saved and applied"))
    }

    private fun handleFullyCommand(session: IHTTPSession, params: Map<String, String>): Response {
        if (!isAuthorized(session, params)) {
            return newFixedLengthResponse(
                Response.Status.OK,
                "application/json",
                errorJson("Please login")
            )
        }
        val cmd = params["cmd"] ?: ""
        return when (cmd) {
            "deviceInfo" -> {
                val info = DeviceTelemetry.buildDeviceInfoJson(DeviceTelemetry.collectSnapshot(context, prefs))
                jsonOk(info)
            }
            "listSettings" -> jsonOk(prefs.toSettingsJson(includeSecrets = false))
            "setStringSetting", "setBooleanSetting" -> {
                val key = params["key"] ?: ""
                val value = params["value"] ?: ""
                val applied = prefs.applySetting(key, value)
                if (applied) {
                    if (key == "screenBrightness") {
                        KioskBus.ui?.setBrightness(prefs.screenBrightness)
                    } else {
                        KioskBus.ui?.applySettings()
                        KioskBus.service?.reloadConfig()
                    }
                    KioskBus.service?.publishStateNow()
                    jsonOk(okJson("Setting $key updated"))
                } else {
                    jsonOk(okJson("Ignored unsupported setting $key"))
                }
            }
            "screenOn" -> { KioskBus.ui?.screenOn(); KioskBus.service?.publishStateNow(); jsonOk(okJson("Screen on")) }
            "screenOff", "forceSleep" -> { KioskBus.ui?.screenOff(); KioskBus.service?.publishStateNow(); jsonOk(okJson("Screen off")) }
            "startScreensaver" -> { KioskBus.ui?.startScreensaver(); KioskBus.service?.publishStateNow(); jsonOk(okJson("Screensaver started")) }
            "stopScreensaver" -> { KioskBus.ui?.stopScreensaver(); KioskBus.service?.publishStateNow(); jsonOk(okJson("Screensaver stopped")) }
            "loadURL", "loadUrl" -> {
                val url = params["url"] ?: ""
                if (url.isNotEmpty()) {
                    KioskBus.ui?.loadUrl(url)
                    jsonOk(okJson("Loaded $url"))
                } else {
                    jsonOk(errorJsonObj("Missing url"))
                }
            }
            "loadStartURL", "loadStartUrl" -> { KioskBus.ui?.loadStartUrl(); jsonOk(okJson("Start URL loaded")) }
            "clearCache" -> { KioskBus.ui?.clearCache(); jsonOk(okJson("Cache cleared")) }
            "restartApp" -> { KioskBus.ui?.restartApp(); jsonOk(okJson("Restarting")) }
            "toForeground" -> { KioskBus.ui?.toForeground(); jsonOk(okJson("Brought to foreground")) }
            "toBackground" -> { KioskBus.ui?.toBackground(); jsonOk(okJson("Sent to background")) }
            "lockKiosk" -> { prefs.kioskMode = true; KioskBus.ui?.setKioskLocked(true); KioskBus.service?.publishStateNow(); jsonOk(okJson("Kiosk locked")) }
            "unlockKiosk" -> { prefs.kioskMode = false; KioskBus.ui?.setKioskLocked(false); KioskBus.service?.publishStateNow(); jsonOk(okJson("Kiosk unlocked")) }
            "enableLockedMode" -> { KioskBus.ui?.setMaintenanceMode(true); KioskBus.service?.publishStateNow(); jsonOk(okJson("Maintenance enabled")) }
            "disableLockedMode" -> { KioskBus.ui?.setMaintenanceMode(false); KioskBus.service?.publishStateNow(); jsonOk(okJson("Maintenance disabled")) }
            "triggerMotion" -> { KioskBus.service?.triggerMotion(); jsonOk(okJson("Motion triggered")) }
            "textToSpeech" -> {
                val text = params["text"] ?: ""
                val locale = params["locale"]
                val queue = params["queue"] == "1" || params["queue"].equals("true", true)
                val msg = KioskBus.service?.speak(text, locale, queue) ?: "Error: Service unavailable"
                jsonOk(if (msg.startsWith("Error:")) errorJsonObj(msg) else okJson(msg))
            }
            "stopTextToSpeech" -> { KioskBus.service?.stopSpeech(); jsonOk(okJson("TTS stopped")) }
            "playSound" -> {
                val url = params["url"] ?: ""
                val stream = params["stream"]?.toIntOrNull()
                KioskBus.service?.playSound(url, stream)
                jsonOk(okJson("Playing"))
            }
            "stopSound" -> { KioskBus.service?.stopSound(); jsonOk(okJson("Stopped")) }
            "setAudioVolume" -> {
                val level = params["level"]?.toIntOrNull() ?: 50
                val stream = params["stream"]?.toIntOrNull()
                KioskBus.service?.setAudioVolume(level, stream)
                jsonOk(okJson("Volume updated"))
            }
            "getCamshot" -> {
                val jpg = KioskBus.service?.captureCamshot() ?: KioskState.lastCamshotJpeg
                if (jpg != null && jpg.isNotEmpty()) {
                    newFixedLengthResponse(Response.Status.OK, "image/jpeg", jpg.inputStream(), jpg.size.toLong())
                } else {
                    newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", errorJson("No camera frame available"))
                }
            }
            "rebootDevice" -> jsonOk(errorJsonObj("Reboot requires root access"))
            else -> jsonOk(errorJsonObj("Unknown command: $cmd"))
        }
    }

    private fun parseQueryParams(session: IHTTPSession): Map<String, String> {
        val result = mutableMapOf<String, String>()
        session.parameters.forEach { (k, v) ->
            if (!v.isNullOrEmpty()) result[k] = v[0]
        }
        return result
    }

    private fun readJsonBody(session: IHTTPSession): JSONObject {
        val len = session.headers["content-length"]?.toIntOrNull() ?: 0
        if (len <= 0) return JSONObject()
        val buf = ByteArray(len)
        val input = session.inputStream
        var readTotal = 0
        while (readTotal < len) {
            val n = input.read(buf, readTotal, len - readTotal)
            if (n <= 0) break
            readTotal += n
        }
        val raw = String(buf, 0, readTotal, StandardCharsets.UTF_8)
        return if (raw.isBlank()) JSONObject() else JSONObject(raw)
    }

    private fun jsonOk(obj: JSONObject): Response {
        return newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", obj.toString())
    }

    private fun okJson(message: String): JSONObject =
        JSONObject().put("status", "OK").put("statustext", message)

    private fun errorJsonObj(message: String): JSONObject =
        JSONObject().put("status", "Error").put("statustext", message)

    private fun errorJson(message: String): String =
        errorJsonObj(message).toString()

    companion object {
        private const val TAG = "HomeWallHttp"
    }
}
