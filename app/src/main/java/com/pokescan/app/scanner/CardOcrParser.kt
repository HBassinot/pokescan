package com.pokescan.app.scanner

data class OcrCardInfo(
    val name: String?,
    val cardNumber: String?,
    val totalCards: String?,
    val setCode: String?
)

object CardOcrParser {

    fun parse(text: String): OcrCardInfo {

        val lines = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        android.util.Log.d(
            "POKESCAN_OCR",
            "LIGNES OCR : ${lines.joinToString(" | ")}"
        )

        // Recherche du numéro : 111/165
        val numberRegex = Regex("""\b(\d{1,3})\s*/\s*(\d{1,3})\b""")
        val numberMatch = numberRegex.find(text)

        val cardNumber = numberMatch?.groupValues?.get(1)
        val totalCards = numberMatch?.groupValues?.get(2)

// Recherche du code d'extension dans le texte OCR
        val setCodeRegex = Regex(
            """\b(MEW|SV\d+|SWSH\d+|SM\d+|XY\d+|BW\d+)\b""",
            RegexOption.IGNORE_CASE
        )

        val setCode = setCodeRegex.find(text)
            ?.value
            ?.uppercase()

        android.util.Log.d("POKESCAN_OCR", "TotalCards : $totalCards")
        android.util.Log.d("POKESCAN_OCR", "numberMatch : ${numberMatch?.value}")
        android.util.Log.d("POKESCAN_OCR", "sectCode : $setCode")


        // Recherche du nom dans les premières lignes
        val name = lines.take(10).firstOrNull { line ->

            line.any { it.isLowerCase() } &&
                    line.any { it.isUpperCase() } &&
                    line.all {
                        it.isLetter() || it.isWhitespace() ||
                                it == '\'' || it == '-'
                    }
        }

        return OcrCardInfo(
            name = name,
            cardNumber = cardNumber,
            totalCards = totalCards,
            setCode = setCode
        )
    }
}