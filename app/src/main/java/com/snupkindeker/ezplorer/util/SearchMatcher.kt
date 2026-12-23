package com.snupkindeker.ezplorer.util

object SearchMatcher {

    private val whitespaceRegex = Regex("\\s+")

    fun buildMatcher(query: String): (String) -> Boolean {
        val hasWildcard = query.indexOf('*') >= 0 || query.indexOf('?') >= 0

        if (hasWildcard) {
            val regex = globToRegex(query)
            return { name -> regex.matches(name) }
        }

        val tokens = query.split(whitespaceRegex).filter { it.isNotEmpty() }
        return { name ->
            tokens.all { token -> name.contains(token, ignoreCase = true) }
        }
    }

    fun globToRegex(glob: String): Regex {
        val sb = StringBuilder("^")
        for (c in glob) {
            when (c) {
                '*' -> sb.append(".*")
                '?' -> sb.append('.')
                '.', '\\', '+', '^', '$', '(', ')', '[', ']', '{', '}', '|' ->
                    sb.append('\\').append(c)
                else -> sb.append(c)
            }
        }
        sb.append('$')
        return Regex(sb.toString(), RegexOption.IGNORE_CASE)
    }
}