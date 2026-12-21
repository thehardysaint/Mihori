package mihon.feature.diagnostics

/**
 * Removes credentials and other secrets from diagnostic text before it leaves the device.
 * Conservative on purpose: it over-redacts rather than risk leaking a token.
 */
object DiagnosticsRedactor {

    const val REDACTED = "[REDACTED]"

    private data class Rule(
        val regex: Regex,
        val replacement: (MatchResult) -> String,
    )

    private val rules = listOf(
        // Credentials embedded in a URL.
        Rule(Regex("(https?://)[^\\s/:@]+:[^\\s/@]+@")) { "${it.groupValues[1]}$REDACTED@" },
        // Well-known token formats.
        Rule(Regex("gh[pousr]_[A-Za-z0-9]{20,}")) { REDACTED },
        Rule(Regex("github_pat_[A-Za-z0-9_]{20,}")) { REDACTED },
        Rule(Regex("(?i)bearer\\s+[A-Za-z0-9._\\-]+")) { "Bearer $REDACTED" },
        // key: value / key=value pairs whose value is a secret. The rest of the line goes too.
        Rule(
            Regex(
                "(?i)\\b(authorization|cookie|set-cookie|password|passwd|pwd|token|api[_-]?key|secret|session)" +
                    "(\\s*[:=]\\s*)[^\\n]+",
            ),
        ) { "${it.groupValues[1]}${it.groupValues[2]}$REDACTED" },
    )

    fun redact(text: String, knownSecrets: List<String> = emptyList()): String {
        var result = text
        knownSecrets.filter { it.length >= 8 }.forEach {
            result = result.replace(it, REDACTED)
        }
        rules.forEach { rule ->
            result = rule.regex.replace(result, rule.replacement)
        }
        return result
    }
}
