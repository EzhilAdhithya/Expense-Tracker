package com.example.expensetracker.export

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.expensetracker.util.money
import java.io.ByteArrayOutputStream

class Row(
    val date: String,
    val type: String,
    val category: String,
    val sub: String,
    val note: String,
    val amount: Long,
    val party: String = "",
    val stage: String = "",
    val room: String = "",
    val ref: String = "",
)

class ReportData(
    val title: String,
    val period: String,
    val income: Long,
    val expense: Long,
    val byCategory: List<Pair<String, Long>>,
    val rows: List<Row>,
)

object Exporter {
    private fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

    fun csv(d: ReportData): ByteArray {
        val extra = d.rows.any { it.party.isNotEmpty() || it.stage.isNotEmpty() || it.room.isNotEmpty() || it.ref.isNotEmpty() }
        val sb = StringBuilder("Date,Type,Category,Sub-category,Note,Amount (INR)")
        if (extra) sb.append(",Paid to or from,Stage,Room,Bill or receipt no")
        sb.append("\n")
        for (r in d.rows) {
            val a = r.amount / 100.0
            sb.append("${r.date},${r.type},${q(r.category)},${q(r.sub)},${q(r.note)},${"%.2f".format(a)}")
            if (extra) sb.append(",${q(r.party)},${q(r.stage)},${q(r.room)},${q(r.ref)}")
            sb.append("\n")
        }
        return ("﻿" + sb.toString()).toByteArray(Charsets.UTF_8) // BOM so Excel reads ₹ and accents
    }

    fun pdf(d: ReportData, summary: Boolean, list: Boolean, charts: Boolean): ByteArray {
        val doc = PdfDocument()
        val w = 595; val h = 842; val m = 40f
        val ink = Paint().apply { color = Color.rgb(14, 27, 38); textSize = 11f; isAntiAlias = true }
        val bold = Paint(ink).apply { typeface = Typeface.DEFAULT_BOLD }
        val sub = Paint(ink).apply { color = Color.rgb(85, 105, 122); textSize = 10f }
        val big = Paint(bold).apply { textSize = 20f }
        val right = Paint(ink).apply { textAlign = Paint.Align.RIGHT }
        val rightBold = Paint(bold).apply { textAlign = Paint.Align.RIGHT }
        var pageNo = 0
        lateinit var page: PdfDocument.Page
        var y = 0f

        fun newPage() {
            if (pageNo > 0) doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
            y = m + 10
            page.canvas.drawText("Page $pageNo", w - m, h - 24f, Paint(sub).apply { textAlign = Paint.Align.RIGHT })
        }
        fun need(space: Float) { if (y + space > h - 50) newPage() }

        newPage()
        page.canvas.drawText(d.title, m, y + 10, big); y += 30
        page.canvas.drawText(d.period, m, y, sub); y += 26

        if (summary) {
            page.canvas.drawText("Income", m, y, sub); page.canvas.drawText("Spent", m + 170, y, sub)
            page.canvas.drawText("Left", m + 340, y, sub); y += 18
            page.canvas.drawText(money(d.income), m, y, bold)
            page.canvas.drawText(money(d.expense), m + 170, y, bold)
            page.canvas.drawText(money(d.income - d.expense), m + 340, y, bold); y += 30

            page.canvas.drawText("By category", m, y, bold); y += 18
            val top = d.byCategory.maxOfOrNull { it.second } ?: 1L
            val bar = Paint().apply { color = Color.rgb(11, 122, 117) }
            for ((name, v) in d.byCategory) {
                need(22f)
                page.canvas.drawText(name, m, y, ink)
                page.canvas.drawText(money(v), w - m, y, right)
                if (charts) {
                    val len = (v.toFloat() / top) * 200f
                    page.canvas.drawRoundRect(m + 150, y - 9, m + 150 + maxOf(len, 2f), y + 1, 3f, 3f, bar)
                }
                y += 20
            }
            y += 10
        }

        if (list) {
            need(40f)
            page.canvas.drawText("Payments", m, y, bold); y += 18
            for (r in d.rows) {
                need(18f)
                val what = if (r.sub.isNotEmpty()) "${r.category} › ${r.sub}" else r.category
                page.canvas.drawText(r.date, m, y, ink)
                page.canvas.drawText(what.take(34), m + 70, y, ink)
                page.canvas.drawText(r.note.take(22), m + 270, y, sub)
                val signed = if (r.type == "INCOME") money(r.amount, true) else money(-r.amount)
                page.canvas.drawText(signed, w - m, y, if (r.type == "INCOME") rightBold else right)
                y += 16
            }
        }
        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }
}
