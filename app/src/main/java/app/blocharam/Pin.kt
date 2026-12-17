package app.blocharam

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.util.Base64
import android.widget.EditText
import android.widget.Toast
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Code secret : jamais écrit en clair, bloqué après 4 erreurs. */
object Pin {
    private fun p(c: Context) = c.getSharedPreferences("bloc_haram", Context.MODE_PRIVATE)

    fun isSet(c: Context): Boolean {
        val s = p(c)
        return !s.getString("pin", "").isNullOrEmpty() || !s.getString("pin_hash", "").isNullOrEmpty()
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, 60000, 256)).encoded

    fun save(c: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        p(c).edit()
            .putString("pin_hash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .remove("pin").putInt("pin_fails", 0).putLong("pin_lock", 0L).apply()
    }

    fun clear(c: Context) {
        p(c).edit().remove("pin").remove("pin_hash").remove("pin_salt")
            .putInt("pin_fails", 0).putLong("pin_lock", 0L).apply()
    }

    private fun check(c: Context, pin: String): Boolean {
        val s = p(c)
        val old = s.getString("pin", "") ?: ""
        if (old.isNotEmpty()) {
            val ok = MessageDigest.isEqual(old.toByteArray(), pin.toByteArray())
            if (ok) save(c, pin)
            return ok
        }
        val h = s.getString("pin_hash", "") ?: ""
        val sa = s.getString("pin_salt", "") ?: ""
        if (h.isEmpty() || sa.isEmpty()) return true
        return MessageDigest.isEqual(Base64.decode(h, Base64.NO_WRAP), hash(pin, Base64.decode(sa, Base64.NO_WRAP)))
    }

    /** Demande le code, puis lance [next]. S'il n'y a pas de code, lance [next] tout de suite. */
    fun ask(act: Activity, message: String, next: () -> Unit) {
        if (!isSet(act)) { next(); return }
        val s = p(act)
        val left = s.getLong("pin_lock", 0L) - System.currentTimeMillis()
        if (left > 0) {
            Toast.makeText(act, "Trop d'essais. Réessaie dans " + (left / 60000 + 1) + " min.", Toast.LENGTH_LONG).show()
            return
        }
        val box = EditText(act).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Code secret"
        }
        AlertDialog.Builder(act).setTitle("Code secret").setMessage(message).setView(box)
            .setPositiveButton("OK") { _, _ ->
                if (check(act, box.text.toString())) {
                    s.edit().putInt("pin_fails", 0).apply()
                    next()
                } else {
                    val f = s.getInt("pin_fails", 0) + 1
                    if (f >= 4) {
                        s.edit().putInt("pin_fails", 0).putLong("pin_lock", System.currentTimeMillis() + 5 * 60_000L).apply()
                        Toast.makeText(act, "Code faux 4 fois. Bloqué 5 minutes.", Toast.LENGTH_LONG).show()
                    } else {
                        s.edit().putInt("pin_fails", f).apply()
                        Toast.makeText(act, "Code faux", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Annuler", null).show()
    }
}
