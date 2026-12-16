package com.selendang3.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONObject

data class HomeDashboardRow(val title: String, val detail: String)

fun homeDashboardRows(update: EstatePackage?, today: LocalDate): List<HomeDashboardRow> {
    val reports = OperationalReports(update, today)
    val month = YearMonth.from(today)
    val monthFormat = DateTimeFormatter.ofPattern("MMM uuuu", Locale.ENGLISH)
    fun label(period: YearMonth) = period.format(monthFormat)
    fun number(value: Double?) = value?.takeIf { it.isFinite() && it >= 0 }
        ?.let { String.format(Locale.US, "%.2f", it) } ?: "Pending"
    val ytd = DashboardYtd(update, today, reports)
    val costs = estateFfbCosts(update)?.takeIf { it.actualPeriod.year == today.year && it.actualPeriod <= month }
    return listOf(
        HomeDashboardRow("Crop Data · mt/ha",
            label(month.minusMonths(1)) + ": " + number(reports.previousYield) + " · " + label(month) + " MTD: " + number(reports.current("sentToMillMtdMtPerHa")) + "\n" +
                ytd.period + ": " + number(ytd.yieldPerHa) + "\nYTD vs Year Budget: " +
                (ytd.annualBudgetProgress?.let { number(it) + "%" } ?: "Pending")),
        HomeDashboardRow("Upkeep and Manuring · %",
            "Weeding: Pending · Manuring: " + (reports.manuringProgress?.let { number(it) + "%" } ?: "Pending")),
        HomeDashboardRow("Estate Cost · Actual YTD · RM/mt",
            "Operation: " + number(costs?.groups?.firstOrNull { it.label == "Operation Cost" }?.actualYtdRmPerTonne) +
                " · GC: " + number(costs?.groups?.firstOrNull { it.label == "General Charges" }?.actualYtdRmPerTonne) +
                "\n" + (costs?.let { "YTD through " + label(it.actualPeriod) } ?: "YTD " + today.year))
    )
}

data class OperationalMetric(val label: String, val value: String, val unit: String)
data class OperationalCard(val title: String, val metrics: List<OperationalMetric>, val period: String)

fun operationalDashboardCards(update: EstatePackage?, today: LocalDate): List<OperationalCard> {
    val reports = OperationalReports(update, today)
    val month = YearMonth.from(today)
    val monthFormat = DateTimeFormatter.ofPattern("MMM uuuu", Locale.ENGLISH)
    fun label(period: YearMonth) = period.format(monthFormat)
    fun number(value: Double?) = value?.takeIf { it.isFinite() && it >= 0 }
        ?.let { String.format(Locale.US, "%.2f", it) } ?: "Pending"
    val ytd = DashboardYtd(update, today, reports)
    val costs = estateFfbCosts(update)?.takeIf { it.actualPeriod.year == today.year && it.actualPeriod <= month }
    return listOf(
        OperationalCard("Crop Production", listOf(
            OperationalMetric(label(month.minusMonths(1)), number(reports.previousYield), "mt/ha"),
            OperationalMetric(label(month) + " MTD", number(reports.current("sentToMillMtdMtPerHa")), "mt/ha"),
            OperationalMetric("Actual YTD", number(ytd.yieldPerHa), "mt/ha"),
            OperationalMetric("YTD / Year Budget", number(ytd.annualBudgetProgress), "%")
        ), ytd.period + (reports.cropDate?.let { " · MTD through $it" } ?: "")),
        OperationalCard("Harvesting Coverage", listOf(
            OperationalMetric("Hectare Completed", number(reports.current("hectaresMtd")), "ha"),
            OperationalMetric("Completed rounds", number(reports.current("roundsMtd")), "rounds")
        ), reports.cropDate?.let { "Report: $it" } ?: "Reporting period pending"),
        OperationalCard("Harvester Productivity", listOf(
            OperationalMetric("Tonnes per mandays", number(reports.current("mtPerHarvesterDayMtd")), "mt/manday"),
            OperationalMetric("Hectare per mandays", number(reports.current("haPerHarvesterDayMtd")), "ha/manday")
        ), reports.cropDate?.let { "MTD through $it" } ?: "Reporting period pending"),
        OperationalCard("Manuring", listOf(
            OperationalMetric("Programme progress", number(reports.manuringProgress), "%")
        ), reports.manuringNote),
        OperationalCard("Weeding", listOf(
            OperationalMetric("Circle", "Pending", "%"),
            OperationalMetric("Selective", "Pending", "%")
        ), "Reporting period pending"),
        OperationalCard("Pest & Disease", listOf(
            OperationalMetric("Affected area", "Pending", "ha"),
            OperationalMetric("Incidence", "Pending", "%")
        ), "Reporting period pending"),
        OperationalCard("Estate Cost", listOf(
            OperationalMetric("Operation Cost", number(costs?.groups?.firstOrNull { it.label == "Operation Cost" }?.actualYtdRmPerTonne), "RM/mt"),
            OperationalMetric("General Charges", number(costs?.groups?.firstOrNull { it.label == "General Charges" }?.actualYtdRmPerTonne), "RM/mt")
        ), costs?.let { "YTD through " + label(it.actualPeriod) } ?: "YTD " + today.year)
    )
}

private class DashboardYtd(update: EstatePackage?, today: LocalDate, reports: OperationalReports) {
    private val month = YearMonth.from(today)
    private val currentYearSummary = update?.yph?.takeIf { it.reportingYear == today.year }
    private val fallback = currentYearSummary?.takeIf {
        it.throughMonth in 1..12 && YearMonth.of(today.year, it.throughMonth) <= month &&
            it.matureAreaHa.isFinite() && it.matureAreaHa > 0
    }
    // Compare eligible months first. A same-month crop report supplies the exact cutoff.
    private val reportDate = reports.ytdDate?.takeUnless { date ->
        fallback != null && fallback.throughMonth > date.monthValue &&
            fallback.actualYtdTonnes?.let { it.isFinite() && it >= 0 } == true
    }
    private val tonnes = if (reportDate != null) reports.ytd("sentToMillYtdMt") else
        fallback?.actualYtdTonnes?.takeIf { it.isFinite() && it >= 0 }
    val yieldPerHa = if (reportDate != null) {
        val area = reports.ytd("areaHa")?.takeIf { it > 0 }
        if (tonnes != null && area != null) (tonnes / area).takeIf { it.isFinite() } else null
    } else fallback?.actualYtdYph
    val annualBudgetProgress = tonnes?.let { actual ->
        val budget = currentYearSummary?.fullYearBudgetTonnes?.takeIf { it.isFinite() && it > 0 } ?: return@let null
        (actual / budget * 100).takeIf { it.isFinite() }
    }
    val period = reportDate?.let { "YTD through $it" } ?: fallback?.let {
        val cutoff = YearMonth.of(today.year, it.throughMonth)
            .format(DateTimeFormatter.ofPattern("MMM uuuu", Locale.ENGLISH))
        "YTD through $cutoff"
    } ?: "YTD ${today.year}"
}

private class OperationalReports(update: EstatePackage?, private val today: LocalDate) {
    private val root = update?.json?.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }
    private fun date(report: JSONObject?): LocalDate? {
        val text = report?.optString("reportDate") ?: return null
        return runCatching { LocalDate.parse(text) }.getOrNull()?.takeIf { it <= today && it.toString() == text }
    }
    private fun number(report: JSONObject?, key: String): Double? = (report?.opt(key) as? Number)?.toDouble()?.takeIf { it.isFinite() && it >= 0 }
    private val crop = root?.optJSONObject("cropProductionReport")?.takeIf { date(it)?.let { d -> YearMonth.from(d) == YearMonth.from(today) } == true }
    val cropDate: LocalDate? get() = date(crop)
    private val ytdCrop = root?.optJSONObject("cropProductionReport")?.takeIf { date(it)?.year == today.year }
    val ytdDate: LocalDate? get() = date(ytdCrop)
    fun ytd(key: String): Double? = number(ytdCrop?.optJSONObject("totals"), key)
    fun current(key: String): Double? = number(crop?.optJSONObject("totals"), key)
    val previousYield: Double? get() {
        val end = YearMonth.from(today).minusMonths(1).atEndOfMonth()
        val history = root?.optJSONArray("cropProductionReportHistory")
        val reports = listOfNotNull(root?.optJSONObject("cropProductionReport")) +
            (0 until (history?.length() ?: 0)).mapNotNull { history?.optJSONObject(it) }
        val previous = reports.filter { it.optBoolean("isCompleteMonth", false) && date(it) == end }
        return if (previous.size == 1) number(previous.single().optJSONObject("totals"), "sentToMillMtdMtPerHa") else null
    }
    private val manuring = root?.optJSONObject("manuringReport")?.takeIf { date(it)?.year == today.year }
    val manuringProgress: Double? get() {
        val applied = number(manuring, "appliedYtdMt") ?: return null
        val programme = number(manuring, "annualProgrammeMt")?.takeIf { it > 0 } ?: return null
        return (applied / programme * 100).takeIf { it.isFinite() && it >= 0 }
    }
    val manuringNote: String get() = if (manuringProgress != null) "YTD through ${date(manuring)} · Applied mt / annual programme mt" else "Reporting period pending"
}

