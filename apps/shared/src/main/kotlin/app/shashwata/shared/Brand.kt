package app.shashwata.shared

/** The one place the name is written. Every name shown to a person comes from here (and from {brand} in content). */
const val BRAND_NAME = "Shashwata R. Baliga"
const val WHATSAPP_NUMBER = "919301034842"
const val SITE_URL = "https://shreemathibaliga.com"

enum class Lang(val code: String, val label: String, val review: String) {
    En("en", "English", "pending"), Hi("hi", "हिन्दी", "pending"), Bn("bn", "বাংলা", "native-pending"), Or("or", "ଓଡ଼ିଆ", "native-pending");
    companion object { fun of(code: String) = entries.firstOrNull { it.code == code } ?: En }
}

object Brand {
    private val local = mapOf(Lang.En to (BRAND_NAME to BRAND_NAME.substringBefore(' ')), Lang.Hi to ("शाश्वता आर. बालिगा" to "शाश्वता"),
        Lang.Bn to ("শাশ্বতা আর. বালিগা" to "শাশ্বতা"), Lang.Or to ("ଶାଶ୍ୱତା ଆର୍. ବାଲିଗା" to "ଶାଶ୍ୱତା"))
    fun full(l: Lang) = local.getValue(l).first
    fun fill(s: String, l: Lang) = s.replace("{brand}", full(l)).replace("{first}", local.getValue(l).second)
}
