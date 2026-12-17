package app.blocharam

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * Lit les mots à l'écran (barre de recherche, titres...). Si un mot haram apparaît,
 * Stop Haram revient en arrière tout de suite, avant même que les images s'affichent.
 */
class GuardAccessibilityService : AccessibilityService() {

    private val words = Regex(
        "femmes? nues?|filles? nues?|fille nue|nue? sexy|nudes?\\b|naked|nudit[ée]|topless|porn|xxx|sexe? video|sex video|vid[ée]o sexe|" +
        "seins nus|gros seins|big boobs|boobs|onlyfans|hentai|nsfw|escort|camgirl|webcam sexy|salope|chatte|bite nue|" +
        "bikini|maillot de bain|lingerie|sexy girls?|hot girls?|belle fille sexy|" +
        "عارية|عاريات|سكس|اباحي|إباحي|نيك|صور بنات|بنات عاريات"
    )
    private val WATCHED = setOf(
        "com.android.chrome", "com.chrome.beta", "com.sec.android.app.sbrowser", "org.mozilla.firefox",
        "com.microsoft.emmx", "com.opera.browser", "com.brave.browser", "com.duckduckgo.mobile.android",
        "com.google.android.youtube", "com.facebook.katana", "com.facebook.lite", "com.instagram.android",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.twitter.android", "com.snapchat.android",
        "com.google.android.googlequicksearchbox", "app.blocharam.browser"
    )
    private var lastHit = 0L
    private var hits = 0

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null) return
        val pkg = e.packageName?.toString() ?: return
        // On surveille seulement les navigateurs et les applis de vidéos / réseaux sociaux.
        if (pkg !in WATCHED) return
        val t = e.eventType
        if (t != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED && t != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            t != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && t != AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        val now = System.currentTimeMillis()
        if (now - lastHit < 1200) return
        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collect(root, sb, intArrayOf(0))
        val txt = sb.toString().lowercase()
        if (words.containsMatchIn(txt)) {
            hits = if (now - lastHit < 6000) hits + 1 else 1
            lastHit = now
            Toast.makeText(this, "Stop Haram : contenu haram bloqué", Toast.LENGTH_SHORT).show()
            performGlobalAction(if (hits >= 2) GLOBAL_ACTION_HOME else GLOBAL_ACTION_BACK)
        }
    }

    private fun collect(n: AccessibilityNodeInfo?, sb: StringBuilder, count: IntArray) {
        if (n == null || count[0] > 600) return
        count[0]++
        n.text?.let { sb.append(it).append(' ') }
        n.contentDescription?.let { sb.append(it).append(' ') }
        for (i in 0 until n.childCount) collect(n.getChild(i), sb, count)
    }

    override fun onInterrupt() {}
}
