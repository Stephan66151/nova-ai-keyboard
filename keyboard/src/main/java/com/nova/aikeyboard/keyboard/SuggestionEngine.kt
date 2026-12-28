package com.nova.aikeyboard.keyboard

import com.nova.aikeyboard.translation.TanglishDetector

/**
 * Offline word completion from a built-in English word list.
 * It does not store or learn what the user types.
 */
object SuggestionEngine {

    private const val MAX_PREFIX = 32

    /** Common English words, roughly ordered by how often they are used. */
    private val commonWords: List<String> = """
        the be to of and a in that have it for not on with he as you do at this but his by from
        they we say her she or an will my one all would there their what so up out if about who
        get which go me when make can like time no just him know take people into year your good
        some could them see other than then now look only come its over think also back after use
        two how our work first well way even new want because any these give day most us is was
        are been has had were said did got made today tomorrow yesterday morning evening night
        hello hi hey thanks thank please sorry welcome goodbye bye yes yeah no okay ok sure fine
        great nice happy sad angry tired excited love like need want hope wish feel felt going
        gone come came coming going doing done make made making take took taking give gave giving
        know knew known think thought see saw seen look looked looking want wanted need needed
        help helped helping work worked working call called calling send sent sending message
        messages text email phone number address name time date meeting meetings project office
        school college class study exam teacher student friend friends family mother father
        brother sister home house room water food coffee tea lunch dinner breakfast money price
        cost payment order delivery shop store market buy sell pay paid bill account bank card
        phone mobile laptop computer keyboard internet network online offline download upload
        file files photo photos video videos music song movie game games play playing watch
        watching read reading write writing book books news update updates status check checked
        start started starting stop stopped finish finished complete completed begin beginning
        continue waiting wait waited ready later soon early quickly slowly really very much many
        more less little few big small long short high low fast slow easy hard simple difficult
        possible important different same better best worse worst first last next previous new old
        young right wrong true false correct wrong error problem solution question answer idea
        story reason result change changed changing keep kept leave left move moved turn turned
        open opened close closed click tap press hold add added remove removed delete deleted
        save saved share shared search find found try tried trying test tested use used using
        build built create created fix fixed check checked update updated install installed
        google nova tamil english tanglish translate translation keyboard typing type typed
        will shall should must might may can could would please kindly sorry congratulations
        welcome birthday anniversary festival holiday travel trip hotel flight train bus car
        bike drive driving road city town village country india chennai madurai coimbatore
        today's tomorrow's thanks for your help please find the attached document let me know
        as soon as possible looking forward hearing from you best regards take care good luck
        have a nice day good morning good night good evening how are you what are you doing
        where are you when will you come why did you call who is this which one is better
    """.trimIndent().split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()

    /** Returns the letters of the word that is being typed at the cursor. */
    fun prefixOf(textBeforeCursor: String): String {
        var start = textBeforeCursor.length
        while (start > 0) {
            val c = textBeforeCursor[start - 1]
            if (c.isLetter() || c == '\'') start-- else break
        }
        return textBeforeCursor.substring(start).takeLast(MAX_PREFIX)
    }

    /** Completes [prefix] with up to [limit] longer words from the word list. */
    fun suggest(prefix: String, limit: Int = 3): List<String> {
        if (prefix.length < 2) return emptyList()
        val lower = prefix.lowercase()
        return commonWords.asSequence()
            .filter { it.length > lower.length && it.startsWith(lower) }
            .take(limit)
            .toList()
    }

    /** Builds the suggestion chips for the current word. */
    fun suggestionsFor(textBeforeCursor: String): List<Suggestion> {
        val prefix = prefixOf(textBeforeCursor)
        val words = suggest(prefix)
        if (words.isEmpty()) return emptyList()
        val capitalize = prefix.firstOrNull()?.isUpperCase() == true
        return words.map { word ->
            Suggestion(
                word = if (capitalize) word.replaceFirstChar { it.uppercaseChar() } else word,
                replaceCount = prefix.length
            )
        }
    }

    /**
     * True when the typed word looks like Tanglish instead of English.
     * Used by the translator to pick a default direction. No text is sent.
     */
    fun looksLikeTanglish(textBeforeCursor: String): Boolean {
        val words = textBeforeCursor.split(' ').filter { it.isNotBlank() }
        return words.isNotEmpty() && TanglishDetector.tanglishWordCount(words.last()) > 0
    }
}
