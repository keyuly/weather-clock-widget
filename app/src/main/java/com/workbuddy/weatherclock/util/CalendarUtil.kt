package com.workbuddy.weatherclock.util

import java.util.Calendar

/** Pure month-grid logic (no Android UI types), so it can be unit tested on the JVM. */
object CalendarUtil {

    data class Cell(val year: Int, val month: Int, val day: Int, val inMonth: Boolean)

    /** Monday-first grid, always 6 rows (42 cells) so the calendar never jumps in height. */
    fun monthGrid(year: Int, month0: Int): List<Cell> {
        val first = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        // Calendar.DAY_OF_WEEK: Sunday=1..Saturday=7 -> Monday=0..Sunday=6
        val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val cursor = (first.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offset) }

        val cells = ArrayList<Cell>(42)
        for (i in 0 until 42) {
            val y = cursor.get(Calendar.YEAR)
            val m = cursor.get(Calendar.MONTH)
            val d = cursor.get(Calendar.DAY_OF_MONTH)
            cells.add(Cell(y, m, d, y == year && m == month0))
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cells
    }
}
