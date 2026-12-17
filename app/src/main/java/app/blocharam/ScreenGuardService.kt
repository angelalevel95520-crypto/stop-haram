package app.blocharam

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Base64
import android.view.Gravity
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ImageView
import androidx.webkit.WebViewAssetLoader
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Stop Haram - mode "tout le téléphone".
 * Il regarde l'écran (YouTube, Facebook, jeux...) quelques fois par seconde.
 * Si l'image est haram, il pose un écran vert par-dessus. Tout reste dans le téléphone.
 */
class ScreenGuardService : Service() {

    companion object {
        const val EXTRA_CODE = "code"
        const val EXTRA_DATA = "data"
        const val ACTION_STOP = "app.blocharam.STOP_GUARD"
        @Volatile var running = false
    }

    private val main = Handler(Looper.getMainLooper())
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private lateinit var judgeWeb: WebView
    private var judgeReady = false
    private var busy = false
    private var cover: LinearLayout? = null
    private var covered = false
    private var coverUntil = 0L
    private var checking = false
    private lateinit var wm: WindowManager
    private var capW = 360
    private var capH = 640
    private var gid = 0
    private var audioRec: AudioRecord? = null
    @Volatile private var audioOn = false
    private var muted = false
    private var musicRun = 0
    private var voiceRun = 0
    private var silentRun = 0
    private var probing = false
    private var audioId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val code = intent?.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = intent?.getParcelableExtra<Intent>(EXTRA_DATA)
        if (data == null || code != Activity.RESULT_OK) { stopSelf(); return START_NOT_STICKY }
        startForegroundNow()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        setupJudge()
        startCapture(code, data)
        running = true
        return START_NOT_STICKY
    }

    private fun startForegroundNow() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("guard", "Stop Haram", NotificationManager.IMPORTANCE_LOW))
        val open = android.app.PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE)
        val stop = android.app.PendingIntent.getActivity(this, 1,
            Intent(this, HomeActivity::class.java).putExtra("stop", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        val n = Notification.Builder(this, "guard")
            .setContentTitle("Stop Haram protège ton téléphone")
            .setContentText("Les images haram sont cachées. Touche ici pour ouvrir.")
            .setSmallIcon(R.drawable.ic_shield)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "Arrêter", stop).build())
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(7, n)
    }

    // ---- Le juge caché (mêmes modèles que le navigateur) ----
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupJudge() {
        judgeWeb = WebView(this)
        judgeWeb.settings.javaScriptEnabled = true
        judgeWeb.settings.domStorageEnabled = true
        judgeWeb.addJavascriptInterface(object {
            @JavascriptInterface fun ready() { main.post { judgeReady = true } }
            @JavascriptInterface fun audioResult(id: Int, music: Boolean, energy: Double, voice: Double) {
                main.post { onAudio(music, energy) }
            }
            @JavascriptInterface fun result(g: Int, json: String) {
                val blur = try { JSONObject(json).optBoolean("blur", true) } catch (e: Exception) { true }
                main.post { onVerdict(g, blur) }
            }
        }, "AndroidJudge")
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        judgeWeb.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)
        }
        judgeWeb.loadUrl("https://appassets.androidplatform.net/assets/judge-host.html")
    }

    // ---- Capture de l'écran ----
    private fun startCapture(code: Int, data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(code, data)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { main.post { stopSelf() } }
        }, main)
        val dm = resources.displayMetrics
        val scale = 1200f / maxOf(dm.widthPixels, dm.heightPixels)
        capW = maxOf(64, (dm.widthPixels * scale).toInt())
        capH = maxOf(64, (dm.heightPixels * scale).toInt())
        reader = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 2)
        display = projection?.createVirtualDisplay("stop-haram", capW, capH, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null)
        main.postDelayed(tick, 1500)
        startAudio()
    }

    // ---- Le son des autres applis (YouTube, Facebook, jeux...) ----
    @SuppressLint("MissingPermission")
    private fun startAudio() {
        val mode = getSharedPreferences("bloc_haram", Context.MODE_PRIVATE).getString("musicMode", "voice")
        if (mode == "off" || Build.VERSION.SDK_INT < 29) return
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        try {
            val cfg = AudioPlaybackCaptureConfiguration.Builder(projection!!)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()
            val fmt = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()
            val rec = AudioRecord.Builder().setAudioPlaybackCaptureConfig(cfg).setAudioFormat(fmt)
                .setBufferSizeInBytes(48000 * 2 * 2).build()
            audioRec = rec
            rec.startRecording()
            audioOn = true
            Thread {
                val buf = ShortArray(24000) // 0,5 seconde
                while (audioOn) {
                    var got = 0
                    while (audioOn && got < buf.size) {
                        val n = rec.read(buf, got, buf.size - got)
                        if (n <= 0) break
                        got += n
                    }
                    if (!audioOn || got < buf.size) continue
                    val bb = java.nio.ByteBuffer.allocate(buf.size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                    for (v in buf) bb.putShort(v)
                    val b64 = Base64.encodeToString(bb.array(), Base64.NO_WRAP)
                    main.post { if (judgeReady) judgeWeb.evaluateJavascript("audioB64(${++audioId},'$b64')", null) }
                }
            }.start()
        } catch (e: Exception) { }
    }

    private fun setMute(on: Boolean) {
        if (muted == on) return
        muted = on
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            if (on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE, 0)
    }

    private fun onAudio(music: Boolean, energy: Double) {
        if (energy < 0.002) {
            // silence : soit la vidéo est calme, soit on a coupé le son. Après un moment, on écoute à nouveau.
            silentRun++
            if (muted && silentRun >= 8) { probing = true; setMute(false); silentRun = 0; musicRun = 0 }
            return
        }
        silentRun = 0
        if (music) { musicRun++; voiceRun = 0 } else { voiceRun++; musicRun = 0 }
        if (!muted && musicRun >= 1) setMute(true)
        else if (muted && voiceRun >= 3) setMute(false)
        probing = false
    }

    private val tick = object : Runnable {
        override fun run() {
            try { step() } catch (e: Exception) { }
            main.postDelayed(this, 150)
        }
    }

    private val COLS = 3
    private val ROWS = 5
    private var baseId = 0
    private var got = 0
    private val bad = BooleanArray(COLS * ROWS)

    private fun step() {
        val now = System.currentTimeMillis()
        if (covered) {
            // Les cases cachées restent 2 secondes, puis on les lève un instant pour revérifier.
            if (!checking && now >= coverUntil && !busy) {
                checking = true
                cover?.visibility = android.view.View.INVISIBLE
                main.postDelayed({ grab() }, 250)
            }
            return
        }
        grab()
    }

    private fun giveUpRecheck() {
        if (checking) { checking = false; cover?.visibility = android.view.View.VISIBLE; coverUntil = System.currentTimeMillis() + 800 }
    }

    private fun grab() {
        if (!judgeReady || busy) { giveUpRecheck(); return }
        val img = reader?.acquireLatestImage()
        if (img == null) { giveUpRecheck(); return }
        val crop: Bitmap
        try {
            val p = img.planes[0]
            val rowPad = p.rowStride - p.pixelStride * capW
            val bmp = Bitmap.createBitmap(capW + rowPad / p.pixelStride, capH, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(p.buffer)
            crop = Bitmap.createBitmap(bmp, 0, 0, capW, capH)
        } finally { img.close() }
        busy = true
        got = 0
        java.util.Arrays.fill(bad, false)
        baseId = gid + 1
        gid += COLS * ROWS
        val who = getSharedPreferences("bloc_haram", Context.MODE_PRIVATE).getString("who", "both") ?: "both"
        // On découpe l'écran en 6 cases : chaque petite image est regardée de près.
        val tw = capW / COLS
        val th = capH / ROWS
        for (r in 0 until ROWS) for (c in 0 until COLS) {
            val tile = Bitmap.createBitmap(crop, c * tw, r * th, tw, th)
            val out = ByteArrayOutputStream()
            tile.compress(Bitmap.CompressFormat.JPEG, 80, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            judgeWeb.evaluateJavascript("judgeB64(${baseId + r * COLS + c},'$b64','$who',true)", null)
        }
    }

    private fun onVerdict(g: Int, blur: Boolean) {
        val i = g - baseId
        if (!busy || i < 0 || i >= COLS * ROWS) return
        bad[i] = blur
        got++
        if (got < COLS * ROWS) return
        busy = false
        checking = false
        if (bad.any { it }) {
            showCover()
            coverUntil = System.currentTimeMillis() + 2000
        } else if (covered) hideCover()
    }

    // ---- Les cases vertes posées par-dessus ----
    private fun showCover() {
        covered = true
        hideCoverViewOnly()
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#FF1E4D39"))
        }
        c.addView(ImageView(this).apply { setImageResource(R.drawable.ic_shield) }, LinearLayout.LayoutParams(260, 260))
        c.addView(TextView(this).apply {
            text = "Image cachée"; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, 30, 0, 6)
        })
        c.addView(TextView(this).apply {
            text = "Stop Haram a protégé tes yeux"; textSize = 14f; setTextColor(Color.parseColor("#D8EBDD")); gravity = Gravity.CENTER
        })
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE)
        try { wm.addView(c, lp); cover = c } catch (e: Exception) { }
    }

    private fun hideCoverViewOnly() {
        cover?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        cover = null
    }

    private fun hideCover() {
        covered = false
        hideCoverViewOnly()
    }

    override fun onDestroy() {
        running = false
        audioOn = false
        try { audioRec?.stop(); audioRec?.release() } catch (e: Exception) { }
        setMute(false)
        main.removeCallbacksAndMessages(null)
        hideCover()
        try { display?.release() } catch (e: Exception) { }
        try { reader?.close() } catch (e: Exception) { }
        try { projection?.stop() } catch (e: Exception) { }
        try { judgeWeb.destroy() } catch (e: Exception) { }
        super.onDestroy()
    }
}
