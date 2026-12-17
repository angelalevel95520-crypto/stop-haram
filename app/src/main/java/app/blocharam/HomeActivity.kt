package app.blocharam

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Écran d'accueil de Stop Haram : un gros bouton pour protéger tout le téléphone. */
class HomeActivity : Activity() {

    private val GREEN = Color.parseColor("#2F6B4F")
    private val DARK = Color.parseColor("#1E4D39")
    private val GOLD = Color.parseColor("#E3BE5B")
    private lateinit var status: TextView
    private lateinit var big: Button
    private lateinit var sub: TextView
    private lateinit var accStatus: TextView
    private lateinit var dnsStatus: TextView

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
    private fun round(c: Int, r: Int) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = DARK
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#F4F1EA")) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(col)

        // En-tête vert
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(DARK, Color.parseColor("#3E8A66")))
            setPadding(dp(20), dp(48), dp(20), dp(36))
        }
        head.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_shield)
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#33FFFFFF")) }
        }, LinearLayout.LayoutParams(dp(110), dp(110)))
        head.addView(TextView(this).apply {
            text = "Stop Haram"; textSize = 32f; setTextColor(Color.WHITE)
            setTypeface(typeface, android.graphics.Typeface.BOLD); gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        })
        head.addView(TextView(this).apply {
            text = "Protège tes yeux et tes oreilles"; textSize = 15f
            setTextColor(Color.parseColor("#D8EBDD")); gravity = Gravity.CENTER
        })
        col.addView(head, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Carte principale
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = round(Color.WHITE, 20)
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        status = TextView(this).apply { textSize = 20f; setTextColor(Color.parseColor("#1D1D1B")); setTypeface(typeface, android.graphics.Typeface.BOLD) }
        sub = TextView(this).apply { textSize = 14f; setTextColor(Color.parseColor("#555555")); setPadding(0, dp(6), 0, dp(14)) }
        big = Button(this).apply {
            setAllCaps(false); textSize = 18f; setTextColor(Color.WHITE)
            setOnClickListener { onBig() }
        }
        card.addView(status); card.addView(sub)
        val what = TextView(this).apply {
            text = "Ce que fait la protection :\n\n" +
                "🙈  Images haram cachées : femmes dévoilées, maillots de bain, nudité, dans toutes les applis (YouTube, Facebook, jeux, navigateur).\n\n" +
                "🔇  Musique coupée : dès qu'il n'y a que de la musique, le son se coupe tout seul. Quand quelqu'un parle, le son revient.\n\n" +
                "🔒  L'analyse des images et du son se fait dans ton téléphone, rien n'est envoyé. Le navigateur protégé, lui, va sur Internet comme tout navigateur.\n\n" +
                "Android va te demander 3 autorisations : le micro (pour écouter le son des applis, rien n'est enregistré), « Afficher par-dessus les autres applis » (pour cacher l'image) et « Enregistrer l'écran ». Dis « Oui » à chaque fois."
            textSize = 14f; setTextColor(Color.parseColor("#333333")); setLineSpacing(0f, 1.15f)
            background = round(Color.parseColor("#EEF5F0"), 14); setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        card.addView(what, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(14) })
        card.addView(big, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(dp(16), dp(-24), dp(16), dp(12))
        col.addView(card, lp)

        fun step(title: String, desc: String, btn: String, onClick: () -> Unit): TextView {
            val t = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = round(Color.WHITE, 16)
                setPadding(dp(18), dp(14), dp(18), dp(14))
            }
            t.addView(TextView(this).apply { text = title; textSize = 17f; setTextColor(Color.parseColor("#1D1D1B")); setTypeface(typeface, android.graphics.Typeface.BOLD) })
            t.addView(TextView(this).apply { text = desc; textSize = 13.5f; setTextColor(Color.parseColor("#444444")); setPadding(0, dp(4), 0, dp(8)); setLineSpacing(0f, 1.12f) })
            val st = TextView(this).apply { textSize = 14f; setTypeface(typeface, android.graphics.Typeface.BOLD); setPadding(0, 0, 0, dp(6)) }
            t.addView(st)
            t.addView(Button(this).apply {
                text = btn; setAllCaps(false); setTextColor(Color.WHITE); background = round(GREEN, 14)
                setOnClickListener { onClick() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
            val l = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            l.setMargins(dp(16), 0, dp(16), dp(12)); col.addView(t, l)
            return st
        }
        accStatus = step("Étape 2 : Bloquer les recherches haram",
            "Dès que tu tapes ou que tu vois un mot haram (par exemple « femme nue »), dans Chrome, YouTube ou n'importe quelle appli, Stop Haram revient en arrière tout de suite, avant que les images s'affichent. C'est la protection la plus rapide.\n\nQuoi faire : appuie sur le bouton, trouve « Stop Haram » dans la liste, appuie dessus, puis mets-le sur « Activé » et dis OK.",
            "Activer le blocage des mots") {
            startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        dnsStatus = step("Étape 3 : Filtre famille (Chrome, Google, YouTube)",
            "Bloque les sites adultes et met Google, Bing et YouTube en mode sécurisé. Les images de la recherche « femme nue » disparaissent. Le filtre est celui de Cloudflare (Famille).\n\nQuoi faire :\n1. Appuie sur le bouton (le nom du filtre est copié).\n2. Va dans Réglages > Connexions > Plus de paramètres de connexion > DNS privé.\n3. Choisis « Nom d'hôte du fournisseur DNS privé », colle le nom, puis Enregistrer.",
            "Copier le nom et ouvrir les réglages") {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("dns", "family.cloudflare-dns.com"))
            Toast.makeText(this, "Nom copié. Colle-le dans « DNS privé ».", Toast.LENGTH_LONG).show()
            try { startActivity(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)) } catch (e: Exception) { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        }
        dnsStatus.text = "À faire une seule fois"; dnsStatus.setTextColor(Color.parseColor("#8A5A00"))

        fun tile(title: String, desc: String, onClick: () -> Unit) {
            val t = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = round(Color.WHITE, 16)
                setPadding(dp(18), dp(14), dp(18), dp(14)); setOnClickListener { onClick() }
            }
            t.addView(TextView(this).apply { text = title; textSize = 17f; setTextColor(Color.parseColor("#1D1D1B")); setTypeface(typeface, android.graphics.Typeface.BOLD) })
            t.addView(TextView(this).apply { text = desc; textSize = 13f; setTextColor(Color.parseColor("#555555")); setPadding(0, dp(3), 0, 0) })
            val l = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            l.setMargins(dp(16), 0, dp(16), dp(12)); col.addView(t, l)
        }
        tile("Réglages", "Qui flouter, musique, pubs, code secret pour les enfants.") {
            startActivity(Intent(this, MainActivity::class.java).putExtra("settings", true).setData(android.net.Uri.parse("about:blank")))
        }
        tile("Navigateur protégé", "Un navigateur avec flou des images, musique retirée et pubs bloquées.") {
            startActivity(Intent(this, MainActivity::class.java).setData(android.net.Uri.parse("https://www.google.com")))
        }
        col.addView(TextView(this).apply {
            text = "L'analyse des images et du son se fait sur ton téléphone."
            textSize = 12f; setTextColor(Color.GRAY); gravity = Gravity.CENTER; setPadding(dp(20), dp(8), dp(20), dp(24))
        })
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume(); refresh()
        if (intent?.getBooleanExtra("stop", false) == true) {
            intent.removeExtra("stop")
            if (ScreenGuardService.running) onBig()
        }
    }

    override fun onNewIntent(i: Intent?) { super.onNewIntent(i); if (i != null) setIntent(i) }

    private fun accEnabled(): Boolean {
        val v = android.provider.Settings.Secure.getString(contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        return v.contains(packageName)
    }

    private fun refresh() {
        if (accEnabled()) { accStatus.text = "Blocage des mots : ACTIF ✔"; accStatus.setTextColor(GREEN) }
        else { accStatus.text = "Blocage des mots : pas encore activé"; accStatus.setTextColor(Color.parseColor("#B3402A")) }
        if (ScreenGuardService.running) {
            status.text = "Étape 1 : protection ACTIVE ✔"; status.setTextColor(GREEN)
            sub.text = "Toutes tes applis sont surveillées : YouTube, Facebook, jeux, navigateur… Les images haram sont cachées."
            big.text = "Arrêter la protection"; big.background = round(Color.parseColor("#8A8A8A"), 16)
        } else {
            status.text = "Étape 1 : protection arrêtée"; status.setTextColor(Color.parseColor("#B3402A"))
            sub.text = "Appuie sur le bouton vert pour protéger tout ton téléphone, dans toutes les applis."
            big.text = "Activer la protection"; big.background = round(GREEN, 16)
        }
    }

    private fun onBig() {
        if (ScreenGuardService.running) {
            Pin.ask(this, "Entre le code pour arrêter la protection.") {
                startService(Intent(this, ScreenGuardService::class.java).setAction(ScreenGuardService.ACTION_STOP))
                big.postDelayed({ refresh() }, 400)
            }
        } else startGuard()
    }

    private fun startGuard() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 11)
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Dis « Oui » : Stop Haram doit écouter le son des applis pour couper la musique. Il n'enregistre rien.", Toast.LENGTH_LONG).show()
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 12)
            return
        }
        if (!android.provider.Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Active « Afficher par-dessus les autres applis » pour Stop Haram, puis reviens.", Toast.LENGTH_LONG).show()
            startActivityForResult(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")), 21)
            return
        }
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
        startActivityForResult(mpm.createScreenCaptureIntent(), 22)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 12) startGuard()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 21) {
            if (android.provider.Settings.canDrawOverlays(this)) startGuard()
        } else if (requestCode == 22 && resultCode == RESULT_OK && data != null) {
            startForegroundService(Intent(this, ScreenGuardService::class.java)
                .putExtra(ScreenGuardService.EXTRA_CODE, resultCode)
                .putExtra(ScreenGuardService.EXTRA_DATA, data))
            Toast.makeText(this, "Protection activée. Ouvre YouTube ou Facebook : tout est surveillé.", Toast.LENGTH_LONG).show()
            big.postDelayed({ refresh() }, 600)
        }
    }
}
