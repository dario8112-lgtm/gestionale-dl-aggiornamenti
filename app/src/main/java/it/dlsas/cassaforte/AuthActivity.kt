package it.dlsas.cassaforte

import androidx.activity.enableEdgeToEdge
import android.content.Intent
import android.os.Bundle
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Si apre quando tocchi "Cassaforte DL" sopra la tastiera: sblocca, scegli l'accesso, compila. */
class AuthActivity : AppCompatActivity() {
    private lateinit var radice: LinearLayout
    private lateinit var campi: Campi

    override fun onCreate(s: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(s)
        window.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE)
        @Suppress("DEPRECATION")
        campi = Campi(intent.getParcelableExtra("idUtente") as AutofillId?, intent.getParcelableExtra("idPassword") as AutofillId?,
            intent.getStringExtra("dominio"), intent.getStringExtra("pacchetto") ?: "")
        radice = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(cSuperficie) }
        setContentView(radice); bordiSistema(radice)
        mostra()
    }

    private fun mostra() {
        radice.removeAllViews(); radice.addView(intestazione("Scegli l'accesso"))
        if (!Vault.sbloccata()) { radice.addView(Sblocco(this) { mostra() }.vista()); return }
        val adatte = Vault.adatte(this, campi.dominio, campi.pacchetto)
        val dove = campi.dominio ?: campi.pacchetto
        radice.addView(testo("Accesso per $dove", 14f, col = cTenue).apply { setPadding(dp(20), dp(14), dp(20), 0) })
        // tutti gli accessi, con quelli adatti a questa app o sito in cima
        val idAdatte = adatte.map { it.id }.toSet()
        val elenco = adatte + Vault.voci.filter { it.id !in idAdatte }
        radice.addView(Elenco(this, if (adatte.isEmpty()) "tocca per compilare" else "in cima quelli per questa app") { scegli(it) }.vista { elenco },
            lp(0).apply { weight = 1f })
        window.decorView.post { currentFocus?.clearFocus(); getSystemService(android.view.inputmethod.InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(window.decorView.windowToken, 0) }
    }

    private fun scegli(v: Voce) {
        Vault.ricorda(this, campi.dominio?.takeIf { it.isNotBlank() } ?: campi.pacchetto, v.id)   // la prossima volta lo propone subito
        setResult(RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, CassaforteAutofill.dataset(this, campi, v)))
        finish()
    }
}
