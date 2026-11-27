package com.dshpet.android.pet

/**
 * 「摸摸头」亲密度：纯本地计数，不上传、不进事件总线。
 *
 * 每 [PER_LEVEL] 次点击升一级，[MAX_LEVEL] 级封顶。只有升级和每 10 次才冒一句台词，
 * 其余点击仍然只走原有的 Q 弹 + 点击音效，避免每戳一下都刷屏。
 */
object Affinity {
    const val PER_LEVEL = 20
    const val MAX_LEVEL = 5

    private val TITLES = listOf("初识", "熟悉", "黏人", "贴贴", "家人")
    private val LEVEL_UP_LINES = listOf(
        "唔…你摸到我了。",
        "手感不错吧？再摸要收费了。",
        "黏上你了，跑不掉啦。",
        "贴贴～今天也一起待着吧。",
        "已经是一家人了。",
    )
    private val TAP_LINES = listOf("嘿嘿。", "还要摸？", "痒……", "呼噜呼噜。", "舒服。")

    /** 累计次数 → 等级（1..[MAX_LEVEL]） */
    fun levelOf(pats: Int): Int = (1 + pats.coerceAtLeast(0) / PER_LEVEL).coerceAtMost(MAX_LEVEL)

    /** 等级 → 称号 */
    fun titleOf(level: Int): String = TITLES[(level - 1).coerceIn(0, TITLES.size - 1)]

    /** 升级台词 */
    fun levelUpLine(level: Int): String =
        LEVEL_UP_LINES[(level - 1).coerceIn(0, LEVEL_UP_LINES.size - 1)]

    /** 每 10 次的闲聊台词（同级内轮换） */
    fun tapLine(pats: Int): String = TAP_LINES[(pats / 10).coerceAtLeast(0) % TAP_LINES.size]
}
