package com.example.expensetracker

import com.example.expensetracker.data.Category
import com.example.expensetracker.data.EXPENSE
import com.example.expensetracker.data.INCOME
import com.example.expensetracker.data.DEFAULT_WS
import com.example.expensetracker.data.RecurringRule
import com.example.expensetracker.data.Seed
import com.example.expensetracker.data.SubCategory
import com.example.expensetracker.data.Txn
import com.example.expensetracker.data.WS_PG
import com.example.expensetracker.data.WS_SITE
import com.example.expensetracker.util.Ledger
import com.example.expensetracker.util.advance
import com.example.expensetracker.util.money
import com.example.expensetracker.util.parseAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoneyTest {
    @Test fun indianGrouping() {
        assertEquals("₹ 12,34,567", money(123_456_700))
        assertEquals("₹ 45,000", money(4_500_000))
        assertEquals("₹ 1,00,000", money(10_000_000))
        assertEquals("₹ 999", money(99_900))
        assertEquals("₹ 0", money(0))
    }

    @Test fun paiseShownOnlyWhenPresent() {
        assertEquals("₹ 1,000.50", money(100_050))
        assertEquals("₹ 5.07", money(507))
    }

    @Test fun signs() {
        assertEquals("−₹ 45,000", money(-4_500_000))
        assertEquals("+₹ 5", money(500, sign = true))
    }

    @Test fun parseKeypadText() {
        assertEquals(45_050L, parseAmount("450.5"))
        assertEquals(1_200L, parseAmount("12"))
        assertEquals(7L, parseAmount("0.07"))
        assertEquals(123L, parseAmount("1.239"))   // extra digits are dropped
        assertEquals(0L, parseAmount("."))
        assertEquals(0L, parseAmount(""))
    }
}

class LedgerTest {
    private val at = 1L
    private val edu = Category("c-edu", "Education", "edu", EXPENSE, false, at)
    private val trip = Category("c-trip", "Goa", "trip", EXPENSE, true, at)
    private val pocket = Category("c-in", "Pocket money", "pocket", INCOME, false, at)
    private val tuition = SubCategory("s-tu", "c-edu", "Tuition fee", at)

    private fun t(id: String, type: String, paise: Long, cat: String, sub: String? = null, day: Long) =
        Txn(id, type, paise, cat, sub, "", day, "UPI", null, at)

    // opening ₹1,000, income ₹40,000, tuition ₹15,000 twice, trip ₹2,500
    private val ledger = Ledger(
        listOf(
            t("1", INCOME, 4_000_000, "c-in", day = 5),
            t("2", EXPENSE, 1_500_000, "c-edu", "s-tu", day = 10),
            t("3", EXPENSE, 1_500_000, "c-edu", "s-tu", day = 200),
            t("4", EXPENSE, 250_000, "c-trip", day = 20),
        ),
        listOf(edu, trip, pocket), listOf(tuition), opening = 100_000,
    )

    @Test fun balanceIsOpeningPlusIncomeMinusExpense() {
        assertEquals(850_000L, ledger.balance)
        assertEquals(4_000_000L, ledger.income())
        assertEquals(3_250_000L, ledger.expense())
    }

    @Test fun subCategoryTotalOverAPeriod() {
        val all = ledger.txns.filter { it.subCategoryId == "s-tu" }
        assertEquals(3_000_000L, ledger.expense(all))
        val early = ledger.inRange(0L..150L).filter { it.subCategoryId == "s-tu" }
        assertEquals(1_500_000L, ledger.expense(early))
        assertEquals(1, early.size)
    }

    @Test fun categoryBreakdownIsSortedLargestFirst() {
        val by = ledger.expenseByCategory(ledger.txns)
        assertEquals(listOf("Education", "Goa"), by.map { it.first.name })
        assertEquals(3_000_000L, by[0].second)
    }

    @Test fun tripTotals() {
        val trips = ledger.tripTotals()
        assertEquals(1, trips.size)
        assertEquals(250_000L, trips[0].second)
        assertEquals(1, trips[0].third)
    }

    @Test fun safePerDayIsZeroWhenNothingIsLeft() {
        assertEquals(0L, Ledger(emptyList(), emptyList(), emptyList(), 0).safePerDay())
    }
}

class RecurrenceTest {
    private fun rule(period: String, every: Int, start: LocalDate) = RecurringRule(
        "r", "rule", EXPENSE, 100, "c", null, period, every,
        start.toEpochDay(), null, start.toEpochDay(), true, 0,
    )

    private fun next(r: RecurringRule, from: Long) = LocalDate.ofEpochDay(advance(r, from))

    @Test fun monthEndKeepsItsAnchorDay() {
        val start = LocalDate.of(2027, 1, 31)
        val r = rule("MONTHLY", 1, start)
        val feb = next(r, start.toEpochDay())
        assertEquals(LocalDate.of(2027, 2, 28), feb)
        assertEquals(LocalDate.of(2027, 3, 31), next(r, feb.toEpochDay()))
    }

    @Test fun everySixMonths() {
        val start = LocalDate.of(2027, 1, 1)
        assertEquals(LocalDate.of(2027, 7, 1), next(rule("MONTHLY", 6, start), start.toEpochDay()))
    }

    @Test fun dailyAndWeekly() {
        val start = LocalDate.of(2027, 3, 1)
        assertEquals(start.plusDays(2), next(rule("DAILY", 2, start), start.toEpochDay()))
        assertEquals(start.plusDays(7), next(rule("WEEKLY", 1, start), start.toEpochDay()))
    }

    @Test fun yearlyFromLeapDay() {
        val start = LocalDate.of(2028, 2, 29)
        assertEquals(LocalDate.of(2029, 2, 28), next(rule("YEARLY", 1, start), start.toEpochDay()))
    }
}

class OrganizationTest {
    @Test fun eachOrganizationGetsItsOwnCategoryIds() {
        val a = Seed.categories("org-a").map { it.category }
        val b = Seed.categories("org-b").map { it.category }
        assertTrue(a.all { it.workspaceId == "org-a" && it.id.startsWith("org-a-") })
        assertTrue(a.map { it.id }.intersect(b.map { it.id }.toSet()).isEmpty())
    }

    @Test fun defaultOrganizationKeepsTheOriginalIds() {
        val d = Seed.categories().map { it.category }
        assertTrue(d.all { it.workspaceId == DEFAULT_WS && it.id.startsWith("seed-") })
    }

    @Test fun educationHasTheStudentSubCategories() {
        val edu = Seed.categories("org-a").first { it.category.name == "Education" }
        assertEquals(listOf("Tuition fee", "Hostel fee", "Mess fee"), edu.subs)
    }
}

class OrganizationTypeTest {
    @Test fun pgHasRentAndDepositCategories() {
        val cats = Seed.categories("pg1", WS_PG).map { it.category }
        assertTrue(cats.any { it.id == Seed.rentId("pg1") && it.kind == INCOME })
        assertTrue(cats.any { it.id == Seed.depositInId("pg1") && it.kind == INCOME })
        assertTrue(cats.any { it.id == Seed.depositOutId("pg1") && it.kind == EXPENSE })
    }

    @Test fun siteHasMaterialsAndLabour() {
        val names = Seed.categories("s1", WS_SITE).map { it.category.name }
        assertTrue("Materials" in names && "Labour" in names)
    }

    @Test fun typeCategoriesAreInsideTheirOrganization() {
        val all = Seed.categories("s1", WS_SITE) + Seed.categories("pg1", WS_PG)
        assertTrue(all.all { it.category.id.startsWith(it.category.workspaceId + "-") })
    }

    private fun t(id: String, type: String, amt: Long, unpaid: Boolean = false, cat: String = "c", tenant: String = "", day: Long = 10) =
        Txn(id, type, amt, cat, null, "", day, "UPI", null, 0, unpaid = unpaid, tenantId = tenant)

    @Test fun unpaidBillIsACostButNotCashOut() {
        val l = Ledger(listOf(t("1", INCOME, 100_000), t("2", EXPENSE, 30_000), t("3", EXPENSE, 20_000, unpaid = true)), emptyList(), emptyList(), 0)
        assertEquals(50_000L, l.expense())
        assertEquals(20_000L, l.owed())
        assertEquals(70_000L, l.balance)
    }

    @Test fun rentPaidCountsOnlyThatTenantsRentInTheRange() {
        val rent = Seed.rentId("pg1")
        val l = Ledger(
            listOf(
                t("1", INCOME, 500_000, cat = rent, tenant = "a", day = 5),
                t("2", INCOME, 200_000, cat = rent, tenant = "a", day = 20),
                t("3", INCOME, 500_000, cat = rent, tenant = "b", day = 5),
                t("4", INCOME, 900_000, cat = Seed.depositInId("pg1"), tenant = "a", day = 5),
                t("5", INCOME, 500_000, cat = rent, tenant = "a", day = 40),
            ),
            emptyList(), emptyList(), 0,
        )
        assertEquals(700_000L, l.rentPaid("pg1", "a", 1L..31L))
    }
}
