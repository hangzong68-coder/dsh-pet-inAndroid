package com.dshpet.android.pet

import java.util.Calendar

/**
 * 「摸摸头」亲密度 2.0 —— 纯本地，不上传、不进事件总线。
 *
 * 设计目标是让「戳一下」和「一直戳」有不同反馈，而不是每次都蹦同一句话：
 *
 * 1. **等级曲线逐步变陡**：20 / 60 / 130 / 240 次累计（而不是每级固定 20 次），越往后越难升；
 * 2. **连击**：400ms 内连点算连击，3 / 5 / 8 连各有一句，8 连之后不再叠加；
 * 3. **烦躁与冷却**：60 秒内摸超过 12 次会被"摸秃"，进入 20 秒冷却，冷却期内不计数也不冒泡；
 * 4. **时段**：每 10 次才说一句，台词按凌晨/早上/中午/晚上换；
 * 5. **每日与连续**：每天第一次、当天摸满 20 次各有一句；跨天保持连续天数，断了重算。
 *
 * 文案按等级分池，等级越高语气越熟。
 */
object Affinity {
    const val MAX_LEVEL = 5

    /** 达到 Lv.1..Lv.5 所需的累计次数（曲线递增） */
    val THRESHOLDS = intArrayOf(0, 20, 60, 130, 240)

    /** 当天摸够多少次算"达标" */
    const val DAILY_GOAL = 20

    /** 60 秒窗口内超过这个次数 → 摸秃 */
    const val ANNOY_LIMIT = 12

    /** 摸秃后的冷却时长 */
    const val COOLDOWN_MS = 20_000L

    /** 连击判定窗口 */
    const val COMBO_MS = 400L

    private val TITLES = listOf("初识", "熟悉", "黏人", "贴贴", "家人")

    private val LEVEL_UP = listOf(
        "唔…你摸到我了。",
        "手感不错吧？再摸要收费了。",
        "黏上你了，跑不掉啦。",
        "贴贴～今天也一起待着吧。",
        "已经是一家人了。",
    )

    /** 连击台词，索引 0/1/2 对应 3/5/8 连 */
    private val COMBO = listOf("别急，一个一个来。", "手很快嘛。", "摸秃了要你赔。")

    private val ANNOYED = listOf("摸秃啦！让我歇会儿…", "秃了秃了，二十秒后再来。")

    private val BUSY = listOf("忙着呢，等会儿再摸。", "在干活，别闹～")

    private val TODAY_FIRST = listOf("今天第一次摸我，记下了。", "又是你啊，早。")

    private val DAILY_DONE = listOf("今天摸够啦，明天继续。", "今日份的摸摸头已达标。")

    private val MILESTONES = mapOf(
        100 to "第一百次。你数得真准。",
        500 to "五百次了，我记住你了。",
        1000 to "一千次…你是真的喜欢我。",
        2000 to "两千次。别走开。",
    )

    // ---- 时段台词：0 凌晨 / 1 早上 / 2 中午 / 3 晚上 ----
    private val TIME_LINES = listOf(
        listOf("这么晚还不睡？", "夜里安静，多摸两下也行。"),
        listOf("早呀。", "早上好，今天也一起。"),
        listOf("吃过饭了吗？", "午后犯困，正好摸两下。"),
        listOf("忙完了？", "晚上好，辛苦啦。"),
    )

    /** 累计次数 → 等级（1..5） */
    fun levelOf(total: Int): Int {
        val t = total.coerceAtLeast(0)
        var lv = 1
        for (i in THRESHOLDS.indices) if (t >= THRESHOLDS[i]) lv = i + 1
        return lv.coerceAtMost(MAX_LEVEL)
    }

    fun titleOf(level: Int): String = TITLES[(level - 1).coerceIn(0, TITLES.size - 1)]

    /** 当前等级内的进度 0f..1f（满级恒为 1f） */
    fun progressOf(total: Int): Float {
        val lv = levelOf(total)
        if (lv >= MAX_LEVEL) return 1f
        val from = THRESHOLDS[lv - 1]
        val to = THRESHOLDS[lv]
        if (to <= from) return 1f
        return ((total - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    }

    /** 距离下一级还差几次（满级为 0） */
    fun remainToNext(total: Int): Int {
        val lv = levelOf(total)
        if (lv >= MAX_LEVEL) return 0
        return (THRESHOLDS[lv] - total).coerceAtLeast(0)
    }

    /** 恰好踩中里程碑时返回次数，否则 null */
    fun milestoneOf(total: Int): Int? = if (MILESTONES.containsKey(total)) total else null

    fun milestoneLine(total: Int): String = MILESTONES[total] ?: ""

    fun levelUpLine(level: Int): String = LEVEL_UP[(level - 1).coerceIn(0, LEVEL_UP.size - 1)]

    fun comboLine(combo: Int): String? = when {
        combo >= 8 -> COMBO[2]
        combo >= 5 -> COMBO[1]
        combo >= 3 -> COMBO[0]
        else -> null
    }

    fun annoyedLine(index: Int = 0): String = ANNOYED[index % ANNOYED.size]

    fun busyLine(index: Int = 0): String = BUSY[index % BUSY.size]

    fun todayFirstLine(index: Int = 0): String = TODAY_FIRST[index % TODAY_FIRST.size]

    fun dailyGoalLine(index: Int = 0): String = DAILY_DONE[index % DAILY_DONE.size]

    /** 按小时取时段文案 */
    fun timeLine(timestampMs: Long, index: Int = 0): String {
        val hour = Calendar.getInstance().apply { timeInMillis = timestampMs }
            .get(Calendar.HOUR_OF_DAY)
        val bucket = when (hour) {
            in 0..5 -> 0
            in 6..10 -> 1
            in 11..16 -> 2
            else -> 3
        }
        val pool = TIME_LINES[bucket]
        return pool[index % pool.size]
    }
}
