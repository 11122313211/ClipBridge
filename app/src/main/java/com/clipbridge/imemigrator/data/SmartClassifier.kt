package com.clipbridge.imemigrator.data

import java.net.URI

/**
 * 纯离线智能语义分类与实体提取引擎（预编译正则，零分配开销）
 */
object SmartClassifier {

    private val URL_REGEX = Regex("""https?://[^\s\u4e00-\u9fa5"'<>]+""", RegexOption.IGNORE_CASE)
    private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val OTP_KEYWORD_REGEX = Regex("""(验证码|校验码|动态码|确认码|取件码|code|otp|pin)""", RegexOption.IGNORE_CASE)
    private val OTP_DIGIT_REGEX = Regex("""\b\d{4,8}\b""")
    private val PURE_CODE_REGEX = Regex("""^\d{4,8}$""")
    private val CODE_SYNTAX_REGEX = Regex(
        """(\{\s*"[^"]+"\s*:|^\s*(fun |class |import |def |const |let |var |SELECT |INSERT |<!DOCTYPE|<html|adb |git |curl )|=>|;\s*$)""",
        setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)
    )

    data class Classification(
        val tags: List<String>,
        val primaryUrl: String? = null,
        val domainHost: String? = null,
        val extractedOtp: String? = null
    )

    fun classify(text: String): Classification {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Classification(emptyList())

        val tags = mutableListOf<String>()
        var primaryUrl: String? = null
        var domainHost: String? = null
        var extractedOtp: String? = null

        // 1. URL & Domain
        val urlMatch = URL_REGEX.find(trimmed)
        if (urlMatch != null) {
            primaryUrl = urlMatch.value.trimEnd('.', ',', ')', ']', '}', ';')
            domainHost = runCatching {
                URI(primaryUrl).host?.removePrefix("www.")
            }.getOrNull()
            tags.add("链接")
        }

        // 2. 验证码 / 取件码
        if (PURE_CODE_REGEX.matches(trimmed)) {
            extractedOtp = trimmed
            tags.add("验证码")
        } else if (trimmed.length <= 160 && OTP_KEYWORD_REGEX.containsMatchIn(trimmed)) {
            val digitMatch = OTP_DIGIT_REGEX.find(trimmed)
            if (digitMatch != null) {
                extractedOtp = digitMatch.value
                tags.add("验证码")
            }
        }

        // 3. 邮箱
        if (EMAIL_REGEX.containsMatchIn(trimmed)) {
            tags.add("邮箱")
        }

        // 4. 代码 / 命令片段
        if (CODE_SYNTAX_REGEX.containsMatchIn(trimmed)) {
            tags.add("代码")
        }

        // 5. 长文本
        if (trimmed.length >= 150) {
            tags.add("长文")
        }

        return Classification(
            tags = tags.distinct(),
            primaryUrl = primaryUrl,
            domainHost = domainHost,
            extractedOtp = extractedOtp
        )
    }
}
