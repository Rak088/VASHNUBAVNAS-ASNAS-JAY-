package com.example.auth

import java.security.SecureRandom
import java.util.Locale

data class CaptchaCharSpec(
    val char: Char,
    val rotationDeg: Float,
    val verticalOffsetRatio: Float
)

data class CaptchaLineSpec(
    val startXRatio: Float,
    val startYRatio: Float,
    val endXRatio: Float,
    val endYRatio: Float
)

data class CaptchaDotSpec(
    val xRatio: Float,
    val yRatio: Float,
    val radiusDp: Float
)

data class CaptchaChallenge(
    val code: String,
    val chars: List<CaptchaCharSpec>,
    val lines: List<CaptchaLineSpec>,
    val dots: List<CaptchaDotSpec>
)

object CaptchaGenerator {
    // Excludes easily confused glyphs: 0, O, 1, I, l
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val CODE_LENGTH = 6
    private val secureRandom = SecureRandom()

    fun generate(): CaptchaChallenge {
        val sb = StringBuilder(CODE_LENGTH)
        val charSpecs = List(CODE_LENGTH) {
            val ch = ALPHABET[secureRandom.nextInt(ALPHABET.length)]
            sb.append(ch)
            CaptchaCharSpec(
                char = ch,
                rotationDeg = (secureRandom.nextFloat() * 32f) - 16f,
                verticalOffsetRatio = (secureRandom.nextFloat() * 0.24f) - 0.12f
            )
        }

        val lines = List(5) {
            CaptchaLineSpec(
                startXRatio = secureRandom.nextFloat() * 0.25f,
                startYRatio = secureRandom.nextFloat(),
                endXRatio = 0.75f + secureRandom.nextFloat() * 0.25f,
                endYRatio = secureRandom.nextFloat()
            )
        }

        val dots = List(28) {
            CaptchaDotSpec(
                xRatio = secureRandom.nextFloat(),
                yRatio = secureRandom.nextFloat(),
                radiusDp = 1.2f + secureRandom.nextFloat() * 1.8f
            )
        }

        return CaptchaChallenge(
            code = sb.toString(),
            chars = charSpecs,
            lines = lines,
            dots = dots
        )
    }

    fun verify(challenge: CaptchaChallenge, userInput: String): Boolean {
        val cleaned = userInput.trim().uppercase(Locale.ROOT)
        return cleaned.length == challenge.code.length && cleaned == challenge.code
    }
}
