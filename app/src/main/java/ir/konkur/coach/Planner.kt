package ir.konkur.coach

import kotlin.math.roundToInt

data class Subject(val name: String, val coef: Int)
data class Block(val title: String, val minutes: Int)

val SUBJECTS = listOf(
    Subject("ریاضی", 4), Subject("فیزیک", 3), Subject("شیمی", 3),
    Subject("زیست‌شناسی", 4), Subject("ادبیات", 4), Subject("عربی", 2),
    Subject("دین و زندگی", 3), Subject("زبان انگلیسی", 2)
)

/** levels: 0 = ضعیف، 1 = متوسط، 2 = قوی. موتور برنامه‌ریز آفلاین و تطبیقی. */
object Planner {
    fun plan(totalMinutes: Int, levels: List<Int>, daysToExam: Int): List<Block> {
        // نزدیک کنکور، وزن درس‌های قوی هم کمی بیشتر می‌شود (تثبیت)
        val urgency = if (daysToExam < 60) 1 else 0
        val weights = SUBJECTS.mapIndexed { i, s -> s.coef * (3 - levels[i] + urgency) }
        val sum = weights.sum().toDouble()
        val reviewMin = (totalMinutes * 0.15 / 5).roundToInt() * 5
        val studyMin = totalMinutes - reviewMin
        val blocks = SUBJECTS.mapIndexed { i, s ->
            Block("مطالعه: ${s.name}", ((studyMin * weights[i] / sum) / 5).roundToInt() * 5)
        }.filter { it.minutes >= 20 }.sortedByDescending { it.minutes }.toMutableList()
        val weakest = levels.indices.minByOrNull { levels[it] * 10 - SUBJECTS[it].coef } ?: 0
        if (reviewMin >= 10) blocks.add(Block("مرور فاصله‌دار: ${SUBJECTS[weakest].name}", reviewMin))
        return blocks
    }
}
