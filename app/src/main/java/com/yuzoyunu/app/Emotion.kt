package com.yuzoyunu.app

import kotlin.math.abs
import kotlin.math.max

/**
 * ease: eşik çarpanı. 1'den küçükse o ifade daha kolay doğrulanır
 * (ör. üzgün ifadesi zor anlaşıldığı için 0.7).
 */
enum class Emotion(val label: String, val emoji: String, val color: Int, val ease: Float = 1f) {
    MUTLU("Mutlu", "😀", 0xFFF5B301.toInt()),
    UZGUN("Üzgün", "😢", 0xFF3D7FD1.toInt(), 0.7f),
    SASKIN("Şaşkın", "😲", 0xFF9B59D0.toInt()),
    SINIRLI("Sinirli", "😠", 0xFFD9432F.toInt()),
    KORKMUS("Korkmuş", "😨", 0xFF5C6BC0.toInt(), 0.9f),
    IGRENMIS("İğrenmiş", "🤢", 0xFF6BA43A.toInt(), 0.9f),
    KUCUMSEYEN("Küçümseyen", "😏", 0xFF8D6E63.toInt(), 0.9f),
    GOZ_KIRPAN("Göz kırpan", "😉", 0xFFEC6FA3.toInt()),
    DIL_CIKARAN("Dil çıkaran", "😛", 0xFFF57C00.toInt()),
    OPUCUK("Öpücük", "😘", 0xFFE91E63.toInt())
}

enum class Difficulty(
    val label: String,
    val threshold: Float,   // ifade eşiği (0..1)
    val holdMs: Long,       // ifadeyi tutma süresi
    val roundMs: Long,      // tur süresi
    val rounds: Int,        // tur sayısı
    val options: Int,       // her turda kaç kart
    val tolerance: Float,   // diğer ifadelerle yakın skora izin verilen fark
    val multiplier: Int     // puan çarpanı
) {
    KOLAY("Kolay", 0.45f, 500, 15_000, 8, 3, 0.15f, 1),
    ORTA("Orta", 0.60f, 700, 12_000, 8, 3, 0.08f, 2),
    ZOR("Zor", 0.75f, 1000, 8_000, 10, 4, 0.03f, 3)
}

/**
 * MediaPipe Face Landmarker blendshape değerlerinden (0..1)
 * her duygu için 0..1 arası benzerlik skoru üretir.
 */
object EmotionScorer {

    fun scores(b: Map<String, Float>): Map<Emotion, Float> {
        fun g(k: String) = b[k] ?: 0f
        fun avg(l: String, r: String) = (g(l) + g(r)) / 2f
        fun c(x: Float) = x.coerceIn(0f, 1f)

        val smileL = g("mouthSmileLeft")
        val smileR = g("mouthSmileRight")
        val smile = (smileL + smileR) / 2f
        val frown = avg("mouthFrownLeft", "mouthFrownRight")
        val browDown = avg("browDownLeft", "browDownRight")
        val browInner = g("browInnerUp")
        val browOuter = avg("browOuterUpLeft", "browOuterUpRight")
        val jawOpen = g("jawOpen")
        val eyeWide = avg("eyeWideLeft", "eyeWideRight")
        val sneer = avg("noseSneerLeft", "noseSneerRight")
        val press = avg("mouthPressLeft", "mouthPressRight")
        val squint = avg("eyeSquintLeft", "eyeSquintRight")
        val chin = g("mouthShrugLower")
        val upperUp = avg("mouthUpperUpLeft", "mouthUpperUpRight")
        val stretch = avg("mouthStretchLeft", "mouthStretchRight")
        val blinkL = g("eyeBlinkLeft")
        val blinkR = g("eyeBlinkRight")
        val tongueRaw = g("tongueOut")
        val pucker = g("mouthPucker")

        val noSmile3 = 1f - c(smile * 3f)
        val noSmile2 = 1f - c(smile * 2f)

        // Özel ifadeler
        val wink = c(abs(blinkL - blinkR) / 0.5f)
        val tongue = c(tongueRaw / 0.35f)
        val kiss = c(pucker / 0.55f) * (1f - c(jawOpen * 2f))
        val asym = abs(smileL - smileR)
        val contempt = (c(asym / 0.3f) * 0.6f + c(max(smileL, smileR) / 0.35f) * 0.4f) *
            (1f - wink * 0.7f)

        // Temel duygular
        val happy = c(smile / 0.55f) * (1f - 0.6f * wink) * (1f - 0.5f * contempt)

        val raised = maxOf(browInner, browOuter, eyeWide)
        val surprised = c(c(jawOpen / 0.35f) * 0.5f + c(raised / 0.5f) * 0.5f) *
            noSmile2 * (1f - 0.5f * c(stretch / 0.5f)) * (1f - 0.7f * tongue) * (1f - 0.7f * kiss)

        // Üzgün: daha hassas (bölenler küçük)
        val sad = c(
            c(frown / 0.25f) * 0.35f +
                c(browInner / 0.30f) * 0.40f +
                c(chin / 0.30f) * 0.25f
        ) * noSmile3 * (1f - 0.5f * c(eyeWide / 0.4f))

        val angry = c(
            c(browDown / 0.5f) * 0.55f +
                c(sneer / 0.35f) * 0.15f +
                c(press / 0.35f) * 0.15f +
                c(squint / 0.45f) * 0.15f
        ) * noSmile3

        val fear = c(
            c(eyeWide / 0.40f) * 0.35f +
                c(browInner / 0.45f) * 0.25f +
                c(stretch / 0.35f) * 0.25f +
                c(jawOpen / 0.25f) * 0.15f
        ) * noSmile3 * (1f - 0.7f * kiss)

        val disgust = c(
            c(sneer / 0.35f) * 0.45f +
                c(upperUp / 0.35f) * 0.30f +
                c(browDown / 0.40f) * 0.15f +
                c(squint / 0.45f) * 0.10f
        ) * noSmile3

        return mapOf(
            Emotion.MUTLU to happy,
            Emotion.UZGUN to sad,
            Emotion.SASKIN to surprised,
            Emotion.SINIRLI to angry,
            Emotion.KORKMUS to fear,
            Emotion.IGRENMIS to disgust,
            Emotion.KUCUMSEYEN to contempt,
            Emotion.GOZ_KIRPAN to wink,
            Emotion.DIL_CIKARAN to tongue,
            Emotion.OPUCUK to kiss
        )
    }
}
