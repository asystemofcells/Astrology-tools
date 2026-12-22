package app.shashwata.shared

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Offline licence check. A licence file is a small JSON document signed with an Ed25519 private key that is never in this repository.
 * The app holds only the public key. Format and the signing script are described in licensing/README.md.
 *
 *   { "v": 1, "product": "workbench", "holder": "A. Name", "issued": "2026-01-31", "expires": "", "sig": "<base64 Ed25519>" }
 *
 * The signed message is the UTF-8 text  "shashwata-licence-v1\nproduct\nholder\nissued\nexpires"  (expires empty for a perpetual licence).
 */
data class Licence(val product: String, val holder: String, val issued: String, val expires: String)
sealed class LicenceStatus {
    data class Licensed(val licence: Licence) : LicenceStatus()
    data class Trial(val daysLeft: Int) : LicenceStatus()
    object TrialEnded : LicenceStatus()
    data class Invalid(val reason: String) : LicenceStatus()
    /** This build carries no publisher key, so licences cannot be sold or checked yet: everything works and nothing asks for one. */
    object NotOffered : LicenceStatus()
}

object Licensing {
    const val TRIAL_DAYS = 14
    fun message(l: Licence) = "shashwata-licence-v1\n${l.product}\n${l.holder}\n${l.issued}\n${l.expires}"

    fun verify(file: String, publicKeyBase64: String, product: String, today: String): LicenceStatus {
        val o = try { kotlinx.serialization.json.Json.parseToJsonElement(file) as kotlinx.serialization.json.JsonObject } catch (e: Exception) { return LicenceStatus.Invalid("not a licence file") }
        fun s(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
        val l = Licence(s("product") ?: return LicenceStatus.Invalid("no product"), s("holder") ?: return LicenceStatus.Invalid("no holder"),
            s("issued") ?: return LicenceStatus.Invalid("no issue date"), s("expires") ?: "")
        val sig = try { Base64.getDecoder().decode(s("sig") ?: return LicenceStatus.Invalid("no signature")) } catch (e: Exception) { return LicenceStatus.Invalid("bad signature encoding") }
        val ok = try {
            val key = KeyFactory.getInstance("Ed25519").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)))
            Signature.getInstance("Ed25519").run { initVerify(key); update(message(l).toByteArray(Charsets.UTF_8)); verify(sig) }
        } catch (e: Exception) { false }
        if (!ok) return LicenceStatus.Invalid("signature does not match")
        if (l.product != product && l.product != "bundle") return LicenceStatus.Invalid("licence is for ${l.product}")
        if (l.expires.isNotEmpty() && l.expires < today) return LicenceStatus.Invalid("licence expired ${l.expires}")
        return LicenceStatus.Licensed(l)
    }

    /** Trial: starts the first time the app asks, lasts [TRIAL_DAYS] days. Dates are ISO yyyy-mm-dd in local time. */
    fun status(store: KeyValueStore, product: String, publicKeyBase64: String, today: String): LicenceStatus {
        if (publicKeyBase64.isBlank()) return LicenceStatus.NotOffered
        store.get("licence")?.let { f -> val v = verify(f, publicKeyBase64, product, today); if (v is LicenceStatus.Licensed) return v }
        val start = store.get("trialStart") ?: today.also { store.put("trialStart", it) }
        val used = daysBetween(start, today)
        return if (used < TRIAL_DAYS) LicenceStatus.Trial(TRIAL_DAYS - used) else LicenceStatus.TrialEnded
    }
    /** Stores the file only if it verifies; returns the result so the screen can say why not. */
    fun enter(store: KeyValueStore, file: String, product: String, publicKeyBase64: String, today: String): LicenceStatus =
        verify(file, publicKeyBase64, product, today).also { if (it is LicenceStatus.Licensed) store.put("licence", file) }

    fun daysBetween(a: String, b: String): Int {
        fun n(s: String): Long { val (y, m, d) = s.split('-').map { it.toInt() }; return app.shashwata.engine.Civil.daysFromCivil(y, m, d) }
        return (n(b) - n(a)).toInt()
    }
    /** The public key shipped in the apps. Replace with the real one from licensing/keygen (see docs/release.md). While it is empty no
     *  licence can be accepted, so the apps do not start a trial or show the licence screen ([LicenceStatus.NotOffered]). */
    const val PUBLIC_KEY_BASE64 = ""
}
