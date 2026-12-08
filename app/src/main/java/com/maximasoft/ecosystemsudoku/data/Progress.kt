package com.maximasoft.ecosystemsudoku.data

import com.maximasoft.ecosystemsudoku.game.Difficulty
import com.maximasoft.ecosystemsudoku.game.Species
import java.util.Calendar

/** Dates as yyyymmdd ints (java.time needs API 26; minSdk is 24). */
object Days {
    fun of(c: Calendar) = c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
    fun today(): Int = of(Calendar.getInstance())
    fun cal(d: Int): Calendar = Calendar.getInstance().apply {
        clear(); set(d / 10000, (d / 100) % 100 - 1, d % 100)
    }
    fun plus(d: Int, days: Int): Int = of(cal(d).apply { add(Calendar.DAY_OF_MONTH, days) })
    fun year(d: Int) = d / 10000
    fun month(d: Int) = (d / 100) % 100
    fun day(d: Int) = d % 100
    private val MONTHS = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    fun monthName(m: Int) = MONTHS[(m - 1).coerceIn(0, 11)]
    fun pretty(d: Int) = "${monthName(month(d))} ${day(d)}, ${year(d)}"
}

class TierStats(val difficulty: Difficulty, val played: Int, val won: Int, val bestSeconds: Int?, val avgSeconds: Int?, val bestScore: Int?) {
    val winRate get() = if (played == 0) 0 else won * 100 / played
}

class Badge(
    val id: String,
    val name: String,
    val description: String,
    val species: Species,
    val earned: Boolean,
    val progress: String,
)

class ProgressSnapshot(
    val played: Int,
    val won: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val tiers: List<TierStats>,
    val dailyDates: Set<Int>,
    val dailyStreak: Int,
    val bestDailyStreak: Int,
    val badges: List<Badge>,
    val totalScore: Long,
) {
    val winRate get() = if (played == 0) 0 else won * 100 / played

    companion object {
        fun of(results: List<GameResult>, today: Int = Days.today()): ProgressSnapshot {
            var cur = 0
            var best = 0
            for (r in results) {
                if (r.won) { cur++; best = maxOf(best, cur) } else cur = 0
            }
            val tiers = Difficulty.entries.map { d ->
                val rs = results.filter { it.difficulty == d.name && it.daily == 0 }
                val wins = rs.filter { it.won }
                TierStats(
                    d, rs.size, wins.size, wins.minOfOrNull { it.seconds },
                    if (wins.isEmpty()) null else wins.sumOf { it.seconds } / wins.size,
                    wins.maxOfOrNull { it.score },
                )
            }
            val dailyWins = results.filter { it.daily != 0 && it.won }
            val dailyDates = dailyWins.map { it.daily }.toSortedSet()
            // current daily streak: ends today, or yesterday if today's is not done yet
            var d = if (today in dailyDates) today else Days.plus(today, -1)
            var dailyStreak = 0
            while (d in dailyDates) { dailyStreak++; d = Days.plus(d, -1) }
            var bestDaily = 0
            var run = 0
            var prev = 0
            for (x in dailyDates) {
                run = if (prev != 0 && Days.plus(prev, 1) == x) run + 1 else 1
                bestDaily = maxOf(bestDaily, run)
                prev = x
            }
            val perMonth = dailyDates.groupingBy { it / 100 }.eachCount().values.maxOrNull() ?: 0
            val perfect = dailyWins.any { it.mistakes == 0 && it.hints == 0 }
            val swift = dailyWins.any { it.seconds < 300 }
            val n = dailyDates.size
            fun b(id: String, name: String, desc: String, s: Species, have: Int, need: Int) =
                Badge(id, name, desc, s, have >= need, "${minOf(have, need)}/$need")
            val badges = listOf(
                b("first", "First Sprout", "Complete your first Daily Biome.", Species.CLOVER, n, 1),
                b("streak3", "Meadow Keeper", "Reach a 3-day daily streak.", Species.RABBIT, bestDaily, 3),
                b("streak7", "Forest Warden", "Reach a 7-day daily streak.", Species.FOX, bestDaily, 7),
                b("streak14", "River Guardian", "Reach a 14-day daily streak.", Species.FROG, bestDaily, 14),
                b("streak30", "Gaia's Chosen", "Reach a 30-day daily streak.", Species.EAGLE, bestDaily, 30),
                b("month15", "Full Moon Grove", "Complete 15 dailies in one month.", Species.SNAKE, perMonth, 15),
                b("perfect", "Perfect Balance", "Solve a daily with no mistakes and no hints.", Species.SUN, if (perfect) 1 else 0, 1),
                b("swift", "Swift Wings", "Solve a daily in under 5 minutes.", Species.CATERPILLAR, if (swift) 1 else 0, 1),
                b("total25", "Seasoned Ranger", "Complete 25 dailies.", Species.BERRY, n, 25),
                b("total100", "Everblooming", "Complete 100 dailies.", Species.CLOVER, n, 100),
            )
            return ProgressSnapshot(
                results.size, results.count { it.won }, cur, best, tiers, dailyDates, dailyStreak, bestDaily,
                badges, results.filter { it.won }.sumOf { it.score.toLong() },
            )
        }
    }
}

fun formatTime(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds / 60) % 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
