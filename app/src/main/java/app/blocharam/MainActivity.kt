package app.blocharam

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.util.Base64
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Stop Haram : un petit navigateur qui floute les images et retire la musique.
 * - web : la page que tu regardes
 * - judgeWeb : un navigateur caché de 1 pixel qui "regarde" les images (modèles dans l'appli)
 * Tout reste dans le téléphone.
 */
class MainActivity : Activity() {

    private val GREEN = Color.parseColor("#2F6B4F")
    private val AD_HOSTS = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "pagead2.googlesyndication.com", "taboola.com", "outbrain.com", "adnxs.com", "adsrvr.org",
        "criteo.com", "criteo.net", "pubmatic.com", "rubiconproject.com", "amazon-adsystem.com",
        "moatads.com", "scorecardresearch.com", "smartadserver.com", "casalemedia.com", "openx.net",
        "adform.net", "teads.tv", "mgid.com", "popads.net", "propellerads.com", "exoclick.com",
        "adcolony.com", "unityads.unity3d.com", "applovin.com", "inmobi.com", "ads.yahoo.com"
    )
    private val HARAM_HOSTS = listOf(
        "pornhub.com",
        "xvideos.com",
        "xnxx.com",
        "xhamster.com",
        "redtube.com",
        "youporn.com",
        "spankbang.com",
        "tube8.com",
        "porn.com",
        "tnaflix.com",
        "beeg.com",
        "eporner.com",
        "hclips.com",
        "txxx.com",
        "motherless.com",
        "brazzers.com",
        "naughtyamerica.com",
        "bangbros.com",
        "realitykings.com",
        "onlyfans.com",
        "fansly.com",
        "chaturbate.com",
        "stripchat.com",
        "bongacams.com",
        "livejasmin.com",
        "camsoda.com",
        "myfreecams.com",
        "cam4.com",
        "xtube.com",
        "thumbzilla.com",
        "fapello.com",
        "erome.com",
        "rule34.xxx",
        "e-hentai.org",
        "nhentai.net",
        "hentaihaven.xxx",
        "hanime.tv",
        "hentaigasm.com",
        "fuq.com",
        "sex.com",
        "pornpics.com",
        "porntrex.com",
        "daftsex.com",
        "sunporno.com",
        "drtuber.com",
        "xxxbunker.com",
        "slutload.com",
        "4tube.com",
        "nuvid.com",
        "vporn.com",
        "pornone.com",
        "pornhat.com",
        "fapality.com",
        "hqporner.com",
        "ixxx.com",
        "xmovies8.com",
        "javhd.com",
        "jav.guru",
        "missav.com",
        "3movs.com",
        "youjizz.com",
        "porndig.com",
        "gotporn.com",
        "analdin.com",
        "upornia.com",
        "hotmovs.com",
        "okxxx.com",
        "bellesa.co",
        "playboy.com",
        "penthouse.com",
        "adultfriendfinder.com",
        "ashleymadison.com"
    )
    private val HARAM_WORDS = Regex("(porn|porno|xxx|nude|nudes|naked|femme nue|femmes nues|fille nue|sexe|sex video|nsfw|onlyfans|hentai|topless|seins nus|escort|camgirl|سكس|عارية)", RegexOption.IGNORE_CASE)
    private val BLOCKED_HTML = "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'></head><body style='font-family:sans-serif;text-align:center;padding:48px 24px;background:#F3F8F5;color:#1B3A2A'><div style='font-size:64px'>&#128737;</div><h2>Stop Haram a bloqu&eacute; cette page</h2><p>Cette recherche ou ce site n'est pas permis.</p></body></html>"

    private fun hostIn(h: String, list: List<String>): Boolean { for (d in list) if (h == d || h.endsWith(".$d")) return true; return false }

    private fun isBad(u: android.net.Uri?): Boolean {
        if (u == null) return false
        val h = (u.host ?: "").lowercase()
        if (hostIn(h, HARAM_HOSTS)) return true
        val engines = listOf("google.", "bing.", "duckduckgo.", "yahoo.", "youtube.", "ecosia.", "qwant.", "yandex.", "brave.")
        if (engines.any { h.contains(it) }) {
            for (k in listOf("q", "query", "search_query", "p", "text")) {
                val v = try { u.getQueryParameter(k) } catch (e: Exception) { null }
                if (v != null && HARAM_WORDS.containsMatchIn(v)) return true
            }
        }
        return false
    }

    private fun safeUrl(u: android.net.Uri): android.net.Uri? {
        val h = (u.host ?: "").lowercase()
        val path = u.path ?: ""
        fun addp(k: String, v: String): android.net.Uri? =
            if (u.getQueryParameter(k) == v) null else u.buildUpon().appendQueryParameter(k, v).build()
        return when {
            h.contains("google.") && path == "/search" -> addp("safe", "active")
            h.contains("bing.") && path.startsWith("/search") -> addp("adlt", "strict")
            h.contains("duckduckgo.") && u.getQueryParameter("q") != null -> addp("kp", "1")
            h.contains("yahoo.") && path.contains("search") -> addp("vm", "r")
            else -> null
        }
    }

    private val BLUR_ERR = "{\"blur\":true,\"reason\":\"erreur\"}"
    private val OK_JSON = "{\"blur\":false,\"reason\":\"ok\"}"

    private lateinit var root: FrameLayout
    private lateinit var content: LinearLayout
    private lateinit var web: WebView
    private lateinit var judgeWeb: WebView
    private lateinit var urlBox: EditText
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var pageScript: String
    private lateinit var userAgent: String

    private var judgeReady = false
    private val backlog = ArrayList<String>()
    private val io = Executors.newFixedThreadPool(3)
    private var gid = 0
    private val waiting = HashMap<Int, Pair<Int, String>>() // gid -> (idPage, clé mémoire)
    private val verdicts = object : LinkedHashMap<String, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 3000
    }

    private var customView: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var scriptFallback = false

    private fun dp(v: Int): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    // ---------------- Réglages ----------------
    private fun settingsJson(): String = JSONObject()
        .put("blur", prefs.getBoolean("blur", true))
        .put("who", prefs.getString("who", "both"))
        .put("musicMode", prefs.getString("musicMode", "voice"))
        .put("music", prefs.getString("musicMode", "voice") != "off")
        .toString()

    private fun pushSettings() {
        web.evaluateJavascript("window.__bhSettings&&__bhSettings(" + settingsJson() + ")", null)
    }

    // ---------------- Démarrage ----------------
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("bloc_haram", Context.MODE_PRIVATE)
        userAgent = WebSettings.getDefaultUserAgent(this)
        pageScript = assets.open("page.android.js").bufferedReader().use { it.readText() }
        val ytScript = assets.open("yt.js").bufferedReader().use { it.readText() }
        pageScript = pageScript + "\n;try{if(/(^|\\.)youtube\\.com\$/.test(location.hostname)){" + ytScript + "}}catch(e){}"

        root = FrameLayout(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Barre du haut
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#F4F1EA"))
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        fun iconBtn(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t; textSize = 18f; setAllCaps(false)
            minWidth = 0; minimumWidth = 0
            setPadding(dp(6), 0, dp(6), 0)
            background = null
            setOnClickListener { onClick() }
        }
        bar.addView(iconBtn("←") { if (web.canGoBack()) web.goBack() }, LinearLayout.LayoutParams(dp(40), dp(44)))
        bar.addView(iconBtn("⟳") { web.reload() }, LinearLayout.LayoutParams(dp(40), dp(44)))
        urlBox = EditText(this).apply {
            setSingleLine(true); textSize = 14f
            hint = "Écris un site ou une recherche"
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
            setOnEditorActionListener { v, _, _ ->
                go(v.text.toString())
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(v.windowToken, 0)
                v.clearFocus()
                true
            }
        }
        bar.addView(urlBox, LinearLayout.LayoutParams(0, dp(44), 1f))
        bar.addView(android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_shield)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(GREEN); cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { showSettings() }
        }, LinearLayout.LayoutParams(dp(44), dp(40)).apply { leftMargin = dp(6); rightMargin = dp(4) })
        content.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Le navigateur visible
        web = WebView(this)
        setupWeb()
        content.addView(web, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(content, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // Le "juge" caché
        judgeWeb = WebView(this)
        setupJudge()
        root.addView(judgeWeb, FrameLayout.LayoutParams(1, 1))

        setContentView(root)

        val first = intent?.data?.toString()
        go(first ?: "https://www.google.com")
        if (intent?.getBooleanExtra("settings", false) == true) main_post_settings()
    }

    private fun main_post_settings() { root.post { showSettings() } }

    private fun go(txt: String) {
        var t = txt.trim()
        if (t.isEmpty()) t = "https://www.google.com"
        val url = when {
            Regex("^[a-zA-Z]+://.*").matches(t) -> t
            Regex("^[^\\s]+\\.[a-zA-Z]{2,}(/.*)?$").matches(t) -> "https://$t"
            else -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(t, "UTF-8")
        }
        if (isBad(android.net.Uri.parse(url))) { web.loadDataWithBaseURL(null, BLOCKED_HTML, "text/html", "utf-8", null); return }
        web.loadUrl(safeUrl(android.net.Uri.parse(url))?.toString() ?: url)
    }

    // ---------------- Navigateur visible ----------------
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWeb() {
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION") allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION") allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setGeolocationEnabled(false)
            safeBrowsingEnabled = true
            @Suppress("DEPRECATION") saveFormData = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }
        web.setDownloadListener { _, _, _, _, _ -> }
        WebView.setWebContentsDebuggingEnabled(false)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        web.addJavascriptInterface(PageBridge(), "__bhBridge")

        // Le script du bouclier est lancé tout au début de chaque page
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, pageScript, setOf("*"))
        } else {
            scriptFallback = true
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                var u = request.url
                if (u.scheme == "http") { u = u.buildUpon().scheme("https").build(); view.loadUrl(u.toString()); return true }
                if (u.scheme != "https") return true
                if (isBad(u)) { view.loadDataWithBaseURL(null, BLOCKED_HTML, "text/html", "utf-8", null); return true }
                val s2 = safeUrl(u)
                if (s2 != null) { view.loadUrl(s2.toString()); return true }
                return false
            }
            override fun onReceivedSslError(view: WebView, handler: android.webkit.SslErrorHandler, error: android.net.http.SslError) {
                handler.cancel()
                view.loadDataWithBaseURL(null, "<html><body style='font-family:sans-serif;padding:24px'><h2>Site non sûr</h2><p>La connexion à ce site n'est pas sécurisée (certificat invalide). Pour ta protection, la page a été bloquée.</p></body></html>", "text/html", "utf-8", null)
            }
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (prefs.getBoolean("ads", true)) {
                    val h = request.url.host ?: ""
                    for (d in AD_HOSTS) {
                        if (h == d || h.endsWith(".$d")) {
                            return WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
                        }
                    }
                }
                return null
            }
            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                if (scriptFallback) view.evaluateJavascript(pageScript, null)
                if (!urlBox.hasFocus() && url != null) urlBox.setText(url)
            }
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                if (url != null && !url.startsWith("data:") && isBad(android.net.Uri.parse(url))) {
                    view.loadDataWithBaseURL(null, BLOCKED_HTML, "text/html", "utf-8", null); return
                }
                if (!urlBox.hasFocus() && url != null) urlBox.setText(url)
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: android.webkit.PermissionRequest) { request.deny() }
            override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: android.webkit.GeolocationPermissions.Callback?) { callback?.invoke(origin, false, false) }
            override fun onCreateWindow(view: WebView?, isDialog: Boolean, isUserGesture: Boolean, resultMsg: android.os.Message?): Boolean = false
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                customView = view; customCb = callback
                view.setBackgroundColor(Color.BLACK)
                root.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                content.visibility = View.GONE
            }
            override fun onHideCustomView() {
                customView?.let { root.removeView(it) }
                customView = null
                customCb?.onCustomViewHidden()
                customCb = null
                content.visibility = View.VISIBLE
            }
        }
    }

    // ---------------- Juge caché ----------------
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupJudge() {
        judgeWeb.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION") allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION") allowUniversalAccessFromFileURLs = false
        }
        judgeWeb.addJavascriptInterface(JudgeBridge(), "AndroidJudge")
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        judgeWeb.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)
        }
        judgeWeb.loadUrl("https://appassets.androidplatform.net/assets/judge-host.html")
    }

    inner class JudgeBridge {
        @JavascriptInterface
        fun ready() {
            runOnUiThread {
                judgeReady = true
                backlog.forEach { judgeWeb.evaluateJavascript(it, null) }
                backlog.clear()
            }
        }

        @JavascriptInterface
        fun result(g: Int, json: String) {
            val w = synchronized(waiting) { waiting.remove(g) } ?: return
            if (w.second.isNotEmpty()) synchronized(verdicts) { verdicts[w.second] = json }
            reply(w.first, json)
        }
    }

    // ---------------- Pont avec les pages ----------------
    inner class PageBridge {
        @JavascriptInterface
        fun getSettings(): String = settingsJson()
        private fun httpsOk(): Boolean = (web.url ?: "").startsWith("https://")

        @JavascriptInterface
        fun judge(pageId: Int, kind: String, payload: String, who: String, pageUrl: String) {
            if (!pageUrl.startsWith("https://")) return
            io.execute { handle(pageId, kind, payload, who, pageUrl) }
        }
    }

    private fun reply(pageId: Int, json: String) {
        runOnUiThread {
            web.evaluateJavascript("window.__bhResolve&&__bhResolve(" + pageId + "," + JSONObject.quote(json) + ")", null)
        }
    }

    private fun handle(pageId: Int, kind: String, payload: String, whoIn: String, pageUrl: String) {
        val who = if (whoIn == "women" || whoIn == "men" || whoIn == "both") whoIn else "both"
        if (payload.length > 12_000_000 || pageUrl.length > 4000) { reply(pageId, BLUR_ERR); return }
        val key = if (kind == "url") "$who|$payload" else ""
        if (key.isNotEmpty()) {
            val cached = synchronized(verdicts) { verdicts[key] }
            if (cached != null) { reply(pageId, cached); return }
        }
        try {
            var small: String? = null
            if (kind == "data") {
                small = payload.substringAfter("base64,", "")
            } else if (payload.startsWith("data:")) {
                small = shrink(Base64.decode(payload.substringAfter("base64,", ""), Base64.DEFAULT))
            } else {
                val got = download(payload, pageUrl)
                if (got == null) { reply(pageId, BLUR_ERR); return }
                if (got.second.contains("svg")) { reply(pageId, OK_JSON); return }
                small = shrink(got.first)
            }
            if (small == null || small.isEmpty()) { reply(pageId, BLUR_ERR); return }
            val g = synchronized(waiting) { val x = ++gid; waiting[x] = Pair(pageId, key); x }
            val js = "judgeB64($g,'$small','$who')"
            runOnUiThread {
                if (judgeReady) judgeWeb.evaluateJavascript(js, null) else backlog.add(js)
            }
        } catch (e: Exception) {
            reply(pageId, BLUR_ERR)
        }
    }

    /** Refuse tout ce qui n'est pas un vrai site public (box, réseau local, téléphone lui-même). */
    private fun isPublicUrl(u: String): Boolean {
        return try {
            val url = URL(u)
            if (url.protocol != "http" && url.protocol != "https") return false
            val addrs = java.net.InetAddress.getAllByName(url.host)
            addrs.none { it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress || it.isMulticastAddress ||
                (it.address.size == 4 && (it.address[0].toInt() and 0xFF) == 100 && (it.address[1].toInt() and 0xC0) == 64) ||
                (it.address.size == 16 && (it.address[0].toInt() and 0xFE) == 0xFC) }
        } catch (e: Exception) { false }
    }

    private fun download(u0: String, referer: String): Pair<ByteArray, String>? {
        var c: HttpURLConnection? = null
        try {
            var u = u0
            var hops = 0
            while (true) {
                if (!isPublicUrl(u)) return null
                val cc = URL(u).openConnection() as HttpURLConnection
                c = cc
                cc.connectTimeout = 10000
                cc.readTimeout = 15000
                cc.instanceFollowRedirects = false
                cc.setRequestProperty("User-Agent", userAgent)
                if (referer.isNotEmpty()) cc.setRequestProperty("Referer", referer)
                val ck = CookieManager.getInstance().getCookie(u)
                if (ck != null) cc.setRequestProperty("Cookie", ck)
                val rc = cc.responseCode
                if (rc in 300..399) {
                    val loc = cc.getHeaderField("Location") ?: return null
                    if (++hops > 5) return null
                    u = URL(URL(u), loc).toString()
                    cc.disconnect()
                    continue
                }
                if (rc !in 200..299) return null
                break
            }
            val cx = c ?: return null
            val ct = cx.contentType ?: ""
            val buf = ByteArrayOutputStream()
            val ins = cx.inputStream
            val tmp = ByteArray(16384)
            var total = 0
            while (true) {
                val n = ins.read(tmp)
                if (n < 0) break
                total += n
                if (total > 15_000_000) return null
                buf.write(tmp, 0, n)
            }
            return Pair(buf.toByteArray(), ct)
        } catch (e: Exception) {
            return null
        } finally {
            c?.disconnect()
        }
    }

    /** Réduit l'image (max 640 px) pour que le juge aille vite. Retourne du base64 JPEG. */
    private fun shrink(bytes: ByteArray): String? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        var s = 1
        while (o.outWidth / (s * 2) >= 640) s *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = s }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o2) ?: return null
        val w = minOf(bmp.width, 640)
        val h = maxOf(1, bmp.height * w / bmp.width)
        val sc = if (w != bmp.width) Bitmap.createScaledBitmap(bmp, w, h, true) else bmp
        val out = ByteArrayOutputStream()
        sc.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    // ---------------- Réglages (écran du bouclier) ----------------
    private fun askPinThen(next: () -> Unit) { Pin.ask(this, "Entre le code pour changer les réglages.", next) }

    private fun startGuard() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 11)
        }
        if (!android.provider.Settings.canDrawOverlays(this)) {
            android.widget.Toast.makeText(this, "Active « Afficher par-dessus les autres applis » pour Stop Haram, puis reviens.", android.widget.Toast.LENGTH_LONG).show()
            startActivityForResult(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")), 21)
            return
        }
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), 22)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 21) {
            if (android.provider.Settings.canDrawOverlays(this)) startGuard()
        } else if (requestCode == 22 && resultCode == RESULT_OK && data != null) {
            val i = Intent(this, ScreenGuardService::class.java)
                .putExtra(ScreenGuardService.EXTRA_CODE, resultCode)
                .putExtra(ScreenGuardService.EXTRA_DATA, data)
            startForegroundService(i)
            android.widget.Toast.makeText(this, "Protection activée. Ouvre YouTube ou Facebook : tout est surveillé.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun showSettings() { askPinThen { showSettingsScreen() } }

    private fun showSettingsScreen() {
        val dlg = android.app.Dialog(this, android.R.style.Theme_Material_Light_NoActionBar)
        val scroll = android.widget.ScrollView(this).apply { setBackgroundColor(Color.parseColor("#F4F1EA")) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(14), dp(24)) }
        scroll.addView(col)

        fun bg(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
        }
        fun txt(t: String, size: Float, color: Int = Color.parseColor("#1D1D1B"), bold: Boolean = false) = TextView(this).apply {
            text = t; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        fun badge(t: String) = TextView(this).apply {
            text = t; textSize = 11f; setTextColor(Color.WHITE)
            background = bg(GREEN, 10); setPadding(dp(8), dp(2), dp(8), dp(2))
        }
        fun card(title: String, desc: String, recommended: Boolean): LinearLayout {
            val c = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = bg(Color.WHITE, 16); setPadding(dp(16), dp(14), dp(16), dp(14))
            }
            val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            head.addView(txt(title, 17f, bold = true), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (recommended) head.addView(badge("Conseillé"))
            c.addView(head)
            c.addView(txt(desc, 13f, Color.parseColor("#555555")).apply { setPadding(0, dp(4), 0, dp(8)) })
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(12)
            col.addView(c, lp)
            return c
        }

        val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(android.widget.ImageView(this).apply {
            setImageResource(R.drawable.ic_shield)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = android.graphics.drawable.GradientDrawable().apply { setColor(GREEN); cornerRadius = dp(14).toFloat() }
        }, LinearLayout.LayoutParams(dp(46), dp(46)).apply { rightMargin = dp(10) })
        titleRow.addView(txt("Stop Haram", 26f, bold = true))
        col.addView(titleRow)
        col.addView(txt("Choisis ce que tu ne veux plus voir ni entendre.", 14f, Color.parseColor("#555555")).apply { setPadding(0, dp(2), 0, dp(14)) })

        // 1. Images
        val c1 = card("Flouter les images",
            "Les photos et les vidéos restent floues tant qu'elles ne sont pas vérifiées. S'il y a une personne ou une tenue indécente, elles restent floues.", true)
        val swBlur = Switch(this).apply { text = "Activé"; isChecked = prefs.getBoolean("blur", true) }
        c1.addView(swBlur)
        c1.addView(txt("Qui flouter ?", 14f, bold = true).apply { setPadding(0, dp(10), 0, 0) })
        val rg = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        rg.addView(RadioButton(this).apply { text = "Les deux (le plus sûr)"; id = 3 })
        rg.addView(RadioButton(this).apply { text = "Les femmes seulement"; id = 1 })
        rg.addView(RadioButton(this).apply { text = "Les hommes seulement"; id = 2 })
        rg.check(when (prefs.getString("who", "both")) { "women" -> 1; "men" -> 2; else -> 3 })
        c1.addView(rg)

        // 2. Musique
        val c2 = card("Musique",
            "La musique peut arriver d'un coup (pubs, vidéos). Choisis ce que l'appli doit faire.", true)
        val rm = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        rm.addView(RadioButton(this).apply { text = "Enlever la musique et garder les voix"; id = 11 })
        rm.addView(RadioButton(this).apply { text = "Couper le son quand il n'y a que de la musique"; id = 12 })
        rm.addView(RadioButton(this).apply { text = "Ne rien faire"; id = 10 })
        rm.check(when (prefs.getString("musicMode", "voice")) { "cut" -> 12; "off" -> 10; else -> 11 })
        c2.addView(rm)
        c2.addView(txt("Version d'essai : quand la musique est forte avec des voix, un peu de musique peut encore passer. On l'améliore.", 12f, Color.parseColor("#8A5A00")).apply { setPadding(0, dp(6), 0, 0) })

        // 3. Pubs
        val c3 = card("Bloquer les pubs",
            "Moins de pubs envahissantes (images, vidéos, musique) sur les sites.", true)
        val swAds = Switch(this).apply { text = "Activé"; isChecked = prefs.getBoolean("ads", true) }
        c3.addView(swAds)

        // 4. Code secret
        val hasPin = Pin.isSet(this)
        val c4 = card("Code secret (mode enfant)",
            "Avec un code, personne ne peut changer ces réglages sans le connaître. Pratique quand tu prêtes ton téléphone à un enfant.", true)
        val pinState = txt(if (hasPin) "Code actuel : mis ✔" else "Pas de code pour l'instant", 13f)
        c4.addView(pinState)
        val pinBtn = Button(this).apply { text = if (hasPin) "Changer le code" else "Mettre un code"; setAllCaps(false) }
        c4.addView(pinBtn)
        pinBtn.setOnClickListener {
            val box = EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
                hint = "4 chiffres ou plus"
            }
            AlertDialog.Builder(this).setTitle("Nouveau code").setView(box)
                .setPositiveButton("OK") { _, _ ->
                    val v = box.text.toString()
                    if (v.length >= 4) {
                        Pin.save(this, v)
                        pinState.text = "Code actuel : mis ✔"
                    } else android.widget.Toast.makeText(this, "Il faut au moins 4 chiffres", android.widget.Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Annuler", null).show()
        }
        if (hasPin) {
            c4.addView(Button(this).apply {
                text = "Enlever le code"; setAllCaps(false)
                setOnClickListener { Pin.clear(this@MainActivity); pinState.text = "Pas de code pour l'instant" }
            })
        }

        // 5. Idées
        val c5 = card("Mes idées pour la suite",
            "• Liste de sites interdits\n" +
            "• Heures d'utilisation du navigateur\n" +
            "• Rapport du jour : combien d'images floues et de musiques coupées\n" +
            "• Mot de passe pour fermer l'appli", false)

        col.addView(txt("L'analyse des images et du son se fait sur ton téléphone. Le navigateur, lui, va sur Internet comme tout navigateur.", 12f, Color.GRAY).apply { setPadding(0, 0, 0, dp(12)) })

        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btns.addView(Button(this).apply {
            text = "Fermer"; setAllCaps(false); setOnClickListener { dlg.dismiss() }
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(6) })
        btns.addView(Button(this).apply {
            text = "Enregistrer"; setAllCaps(false); setTextColor(Color.WHITE); setBackgroundColor(GREEN)
            setOnClickListener {
                prefs.edit()
                    .putBoolean("blur", swBlur.isChecked)
                    .putBoolean("ads", swAds.isChecked)
                    .putString("who", when (rg.checkedRadioButtonId) { 1 -> "women"; 2 -> "men"; else -> "both" })
                    .putString("musicMode", when (rm.checkedRadioButtonId) { 12 -> "cut"; 10 -> "off"; else -> "voice" })
                    .apply()
                pushSettings()
                web.reload()
                dlg.dismiss()
            }
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { leftMargin = dp(6) })
        col.addView(btns)

        dlg.setContentView(scroll)
        dlg.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (customView != null) { web.webChromeClient?.onHideCustomView(); return }
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        web.destroy()
        judgeWeb.destroy()
        super.onDestroy()
    }
}
