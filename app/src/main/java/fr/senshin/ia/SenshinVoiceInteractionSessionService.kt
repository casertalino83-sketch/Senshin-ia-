// PROJECT CONTINUITY — before modifying this file, read SENSHINIA_START_HERE.md.
// Log each new change/test in .senshinia/CHANGE_LOG.md; update PROJECT_STATUS.md
// and .senshinia/CONTINUITY.md. Keep the detailed history in those documents.
package fr.senshin.ia

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionSession
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.service.voice.VoiceInteractionSessionService

class SenshinVoiceInteractionSessionService : VoiceInteractionSessionService() {
    companion object {
        @Volatile private var activeSession: SenshinVoiceInteractionSession? = null

        /**
         * Keep the system-owned assistant surface alive until MainActivity confirms it
         * has actually received the wake request. Hiding it immediately after
         * startAssistantActivity() races ActivityTaskManager on a locked screen.
         */
        fun dismissAfterActivityLaunched() {
            activeSession?.dismissAfterActivityLaunched()
        }

        private fun attach(session: SenshinVoiceInteractionSession) {
            activeSession = session
        }

        internal fun detachSession(session: SenshinVoiceInteractionSession) {
            if (activeSession === session) activeSession = null
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i("SenshiniaWake", "VoiceInteractionSessionService lié par Android.")
    }

    override fun onNewSession(args: android.os.Bundle): VoiceInteractionSession {
        Log.i("SenshiniaWake", "Android crée une nouvelle session Assistant.")
        return SenshinVoiceInteractionSession(this).also(::attach)
    }

    override fun onDestroy() {
        activeSession = null
        super.onDestroy()
    }
}

class SenshinVoiceInteractionSession(context: android.content.Context) : VoiceInteractionSession(context) {
    private val sessionHandler = Handler(Looper.getMainLooper())
    private var hideWatchdog: Runnable? = null
    private var activityLaunchRetry: Runnable? = null
    @Volatile private var activityLaunchConfirmed = false
    private var pendingWakeRequestId = 0L
    private var sessionStatusView: TextView? = null

    override fun onCreateContentView(): View {
        val density = context.resources.displayMetrics.density
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                (24f * density).toInt(),
                (18f * density).toInt(),
                (24f * density).toInt(),
                (18f * density).toInt()
            )
            background = GradientDrawable().apply {
                setColor(Color.rgb(15, 23, 34))
                cornerRadius = 22f * density
                setStroke((1.2f * density).toInt(), Color.rgb(232, 83, 104))
            }
        }
        val title = TextView(context).apply {
            text = "SENSHINIA"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        val status = TextView(context).apply {
            text = "Réveil détecté • ouverture en cours…"
            setTextColor(Color.rgb(204, 215, 229))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
            setPadding(0, (6f * density).toInt(), 0, 0)
        }
        sessionStatusView = status
        panel.addView(title)
        panel.addView(status)
        Log.i("SenshiniaWake", "Interface système de la session Assistant créée.")
        return panel
    }

    override fun onPrepareShow(args: android.os.Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        // Keep the system-owned Assistant surface visible during keyguard wake-up.
        // MainActivity replaces it once its own window has actually gained focus.
        setUiEnabled(true)
        Log.i("SenshiniaWake", "Session Assistant préparée avec interface visible.")
    }

    override fun onShow(args: android.os.Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val wakeRequestId = args?.getLong("fr.senshin.ia.WAKE_REQUEST_ID", 0L) ?: 0L
        val wakeCommand = args?.getString(MainActivity.EXTRA_WAKE_COMMAND).orEmpty()
        pendingWakeRequestId = wakeRequestId
        activityLaunchConfirmed = false
        sessionStatusView?.text = "Écran verrouillé • Senshinia s'ouvre…"
        val launch = Intent(context, MainActivity::class.java).apply {
            action = if (wakeRequestId > 0L) MainActivity.ACTION_WAKE_WORD else MainActivity.ACTION_HEADSET_VOICE
            // startAssistantActivity adds NEW_TASK itself; keep only the
            // launch-mode flags that control reuse of an existing MainActivity.
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_START_VOICE, true)
            if (wakeRequestId > 0L) putExtra(MainActivity.EXTRA_WAKE_REQUEST_ID, wakeRequestId)
            if (wakeCommand.isNotBlank()) putExtra(MainActivity.EXTRA_WAKE_COMMAND, wakeCommand)
        }

        // This system lock keeps the CPU awake while Android brings the Activity
        // above the keyguard. The system releases it when we hide the session.
        setKeepAwake(true)
        activityLaunchRetry?.let(sessionHandler::removeCallbacks)
        hideWatchdog?.let(sessionHandler::removeCallbacks)
        hideWatchdog = Runnable {
            if (activityLaunchConfirmed) return@Runnable
            Log.e("SenshiniaWake", "Le watchdog Assistant expire : MainActivity n'a pas confirmé son ouverture après deux tentatives.")
            if (pendingWakeRequestId > 0L) {
                SenshinVoiceInteractionService.failWakeConversation(
                    context,
                    pendingWakeRequestId,
                    "Android n'a pas ouvert l'écran Senshin après deux tentatives."
                )
            }
            setKeepAwake(false)
            hide()
        }.also { sessionHandler.postDelayed(it, 12_000L) }

        // HyperOS can delay the first activity transition when it wakes the display.
        // Retry once with the same request ID; MainActivity de-duplicates deliveries.
        activityLaunchRetry = Runnable {
            if (activityLaunchConfirmed) return@Runnable
            try {
                startAssistantActivity(launch)
                Log.w("SenshiniaWake", "Seconde tentative startAssistantActivity pour la requête " + wakeRequestId + ".")
            } catch (error: Exception) {
                Log.e("SenshiniaWake", "Seconde tentative d'ouverture Assistant refusée.", error)
            }
        }.also { sessionHandler.postDelayed(it, 2_400L) }

        try {
            // This system-authorized API is the supported path for bringing an assistant
            // Activity to the foreground while the device is locked.
            startAssistantActivity(launch)
            Log.i(
                "SenshiniaWake",
                if (wakeRequestId > 0L) "startAssistantActivity appelé pour le réveil " + wakeRequestId + "."
                else "startAssistantActivity appelé."
            )
            // MainActivity dismisses the session only after onCreate/onNewIntent receives the request.
        } catch (error: Exception) {
            Log.e("SenshiniaWake", "Première tentative startAssistantActivity refusée ; une reprise est programmée.", error)
            // Keep the system-owned session and CPU awake while the retry is pending.
            activityLaunchRetry?.let(sessionHandler::removeCallbacks)
            activityLaunchRetry = Runnable {
                if (activityLaunchConfirmed) return@Runnable
                try {
                    startAssistantActivity(launch)
                    Log.w("SenshiniaWake", "Tentative de reprise startAssistantActivity exécutée.")
                } catch (retryError: Exception) {
                    Log.e("SenshiniaWake", "Reprise startAssistantActivity refusée.", retryError)
                }
            }.also { sessionHandler.postDelayed(it, 900L) }
        }
    }

    fun dismissAfterActivityLaunched() {
        sessionHandler.post {
            activityLaunchConfirmed = true
            activityLaunchRetry?.let(sessionHandler::removeCallbacks)
            activityLaunchRetry = null
            hideWatchdog?.let(sessionHandler::removeCallbacks)
            hideWatchdog = null
            pendingWakeRequestId = 0L
            Log.i("SenshiniaWake", "MainActivity a confirmé son lancement ; fermeture propre de la session Assistant.")
            setKeepAwake(false)
            sessionStatusView?.text = "Senshinia ouverte."
            SenshinVoiceInteractionSessionService.detachSession(this)
            hide()
        }
    }

    override fun onDestroy() {
        activityLaunchRetry?.let(sessionHandler::removeCallbacks)
        activityLaunchRetry = null
        hideWatchdog?.let(sessionHandler::removeCallbacks)
        hideWatchdog = null
        setKeepAwake(false)
        sessionStatusView = null
        SenshinVoiceInteractionSessionService.detachSession(this)
        super.onDestroy()
    }
}
