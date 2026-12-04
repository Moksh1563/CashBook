package app.cashbook.domain

/** Turns what the user types in the search box into database query parameters. */
object Search {
    private const val ESCAPE = '\\'

    /** A SQL LIKE pattern matching [query] anywhere, with `%`, `_` and `\` taken literally. */
    fun likePattern(query: String): String {
        val escaped = buildString {
            query.trim().forEach { char ->
                if (char == ESCAPE || char == '%' || char == '_') append(ESCAPE)
                append(char)
            }
        }
        return "%$escaped%"
    }

    /** When the query is a number, the exact amount it stands for (so "500" finds ₹500 entries). */
    fun amountMinor(query: String): Long? = Money.parse(query)
}
