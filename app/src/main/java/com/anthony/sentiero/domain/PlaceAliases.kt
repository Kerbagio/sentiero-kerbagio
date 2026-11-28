// Domain layer (pure rule): Lebanese places are written many ways in Latin letters ("Bcharre",
// "Becharre", "Bsharri"), but Open-Meteo's place search knows one spelling per place. This table
// turns common spellings into one it finds. Plain Kotlin, JVM-tested, no Android imports.
package com.anthony.sentiero.domain

import java.text.Normalizer
import java.util.Locale

/**
 * The text to send to the place search for what the user typed: the known spelling when the
 * typed text is a listed variant, otherwise the typed text itself (trimmed).
 */
fun placeSearchQuery(typed: String): String = PLACE_ALIASES[normalizePlaceName(typed)] ?: typed.trim()

/** Lowercase, accents removed, hyphens and apostrophes as spaces, single spaces: "Bécharré " → "becharre". */
fun normalizePlaceName(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "") // the accent marks NFD split off
        .lowercase(Locale.ROOT)
        .replace('-', ' ')
        .replace('\'', ' ')
        .trim()
        .replace(Regex("\\s+"), " ")

/**
 * Spelling Open-Meteo finds (in Lebanon) → normalized spellings people type that find nothing by themselves.
 * Generated on 28 Nov 2026 by checking every entry against the live API: each spelling on the
 * left returned a Lebanese place, and each one on the right returned none. To add one, check
 * both with the API first. Places Open-Meteo doesn't list at all (Baskinta, Laqlouq, Diman,
 * Chouwen, Jeita, Qadisha, Zaarour) can't be fixed here: the field says to try the nearest village.
 */
val ALIASES_BY_PLACE: Map<String, List<String>> = mapOf(
    "Aammiq" to listOf("aamik", "amik", "ammik", "ammik bekaa", "ammiq"),
    "Aanjar" to listOf("aanjar bekaa", "anjar", "anjarr", "anjer"),
    "Aarsal" to listOf("aarsal bekaa", "arsal", "ersal"),
    "Afqa" to listOf("afkah", "afqaa", "afqah"),
    "Ain Ebel" to listOf("aain ebel", "ain ebl", "ain ibl", "ein ebel"),
    "Ain Zhalta" to listOf("aain zhalta", "ain zahalta", "ain zehalta", "ainzhalta", "ein zehalta", "ein zhalta"),
    "Akura" to listOf("aakoura", "aaqoura", "akkoura", "akoura", "aqoura", "aqura"),
    "Aley" to listOf("aalay", "alay"),
    "Baalbek" to listOf("baalback", "baalbak", "baalbakk", "baalbec", "baalbeck", "balbek"),
    "Baruk" to listOf("al barouk", "barook", "barouk", "barouk chouf", "barouk el chouf"),
    "Batroun" to listOf("al batroun", "batroon", "batrun", "el batroun"),
    "Bchaale" to listOf("bchaaleh", "bchaaleh batroun", "bshaale", "bshaaleh"),
    "Beirut" to listOf("bairut", "bayrut", "beirout", "beyrut"),
    "Beit ed Dine" to listOf("beit eddin", "beit eddine", "beit edine", "beit el din", "beit el dine", "beiteddin", "beiteddine", "btedin"),
    "Bhamdoun" to listOf("bhamdoun village", "bhamdoune", "bhamdun"),
    "Bikfaya" to listOf("bekfaya", "bekfayya", "bikfayia", "bikfayya"),
    "Bkassine" to listOf("bkaasine", "bkassine jezzine"),
    "Bmahray" to listOf("bmhray", "bmohray"),
    "Bqaa Kafra" to listOf("bekaa kafra", "bkaa kafra", "bkaakafra", "bqa kafra", "bqaa kafraa", "bqaakafra"),
    "Broummana" to listOf("broumana", "broumanna", "brumana", "brummanah"),
    "Bsharri" to listOf("bcharre", "bcharreh", "bcharri", "bcherri", "becharre", "bshari", "bsharre", "bsharreh", "bsherre", "bsherri", "bshirri"),
    "Byblos" to listOf("jbayl", "jbeil", "jbeil byblos", "jbeyl"),
    "Chtaura" to listOf("chtaurah", "chtora", "chtoura", "shtaura", "shtoura"),
    "Dahr el Baidar" to listOf("dahr al beidar", "dahr baidar", "dahr el baydar", "dahr el beidar"),
    "Deir el Qamar" to listOf("dair el qamar", "dayr al qamar", "deir al kamar", "deir al qamar", "deir el kamar", "deir elqamar"),
    "Dhour ech Choueir" to listOf("dhour chweir", "dhour el choueir", "dhour el shweir", "dhour shoueir", "dhour shweir", "dour choueir"),
    "Douma" to listOf("douma batroun", "doumah"),
    "Ehden" to listOf("edhen", "ehdene", "ehdin", "ihdin"),
    "Ehmej" to listOf("ehmaj", "ehmeij", "ehmij", "ihmij"),
    "El Hermel" to listOf("al hermel", "hermel", "hirmel"),
    "Falouqha" to listOf("falouga", "falougha", "falougha metn", "faloughah", "faluga"),
    "Faqra" to listOf("fakra", "fakraa", "faqra club", "faqraa"),
    "Faraya" to listOf("faraiyya", "farayya", "fariya", "fraya"),
    "Ghazir" to listOf("ghazir kesrouan", "ghazire"),
    "Hadchit" to listOf("hadsheet", "hadshite"),
    "Hadet ej Jobbe" to listOf("hadath al jibbah", "hadath el jebbe", "hadath el jebbeh", "hadath el jobbe", "hadath jebbe", "hadchit el jebbe", "hadeth el jebbeh"),
    "Halba" to listOf("halba akkar", "halbah"),
    "Hammana" to listOf("hamana", "hammanah"),
    "Harissa" to listOf("harissa kesrouan", "harrisa"),
    "Hasbaya" to listOf("hasbaiya el wadi", "hasbaiyya", "hasbaya el wadi"),
    "Hasroun" to listOf("hasroon", "hasroune", "hasrune"),
    "Hrajel" to listOf("hrajel kesrouan", "hrajil"),
    "Jezzine" to listOf("jazzin", "jazzine", "jezine", "jizzin", "jizzine"),
    "Jounieh" to listOf("jounieh kesrouan", "jouniye", "jouniyeh", "jounyeh", "junieh", "juniyah"),
    "Kfar Hilda" to listOf("kfar helda", "kfarhelda", "kfarhilda"),
    "Kfar Nabrakh" to listOf("kfar nabrach", "kfarnabrach", "kfarnabrakh"),
    "Kfar Qouq" to listOf("kfarqouq"),
    "Kfar Selouan" to listOf("kfar silwan", "kfarselouan", "kfarselwan", "kfarsilwan"),
    "Kfardebian" to listOf("kfar debian", "kfar debiane", "kfar dibian", "kfar dibiane", "kfardebiane", "kfardebiyan", "kfardebyan", "kfardibian"),
    "Kobayat" to listOf("kobayet", "kobayyat", "qbayat", "qobaiyat", "qobayat", "qoubayat"),
    "Kousba" to listOf("kosba", "koussba"),
    "Maasser ech Chouf" to listOf("maaser", "maaser el chouf", "maaser el shouf", "maasser chouf", "maasser el chouf", "maasser el shouf"),
    "Mairouba" to listOf("mayrouba", "mayrouba kesrouan", "mayroubah"),
    "Marjayoun" to listOf("marj ayoun", "marjayun", "marjeyoun"),
    "Mechmech" to listOf("mashmash", "mechmech jbeil"),
    "Mrouj" to listOf("mrooj", "mruj"),
    "Nabatieh" to listOf("nabatiyah", "nabatiyeh et tahta"),
    "Qartaba" to listOf("kartaba", "kartabah", "qartabah", "qertaba"),
    "Rachaiya" to listOf("rachaiya el wadi", "rachaya", "rachaya el wadi", "rashaiya", "rashaya", "rashaya al wadi"),
    "Saoufar" to listOf("sofar", "soufar"),
    "Sidon" to listOf("saida sidon", "saidaa", "sayda"),
    "Taanayel" to listOf("taanail", "taanayil", "taanayl", "tanayel"),
    "Tannourine" to listOf("tannoreen", "tannoureen", "tannourine el tahta", "tanourin", "tanourine"),
    "Tripoli" to listOf("tarablus", "trabloss", "trablus", "trabulus"),
    "Tyre" to listOf("soor", "sour tyre"),
    "Yahchouch" to listOf("yahchouche", "yahshouch", "yahshoush"),
    "Zahle" to listOf("zahleh", "zahli"),
    "Zgharta" to listOf("zgharta ehden", "zghartah", "zghorta"),
)

private val PLACE_ALIASES: Map<String, String> =
    ALIASES_BY_PLACE.flatMap { (place, spellings) -> spellings.map { it to place } }.toMap()
