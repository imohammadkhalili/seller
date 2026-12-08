package com.example

import com.example.domain.JalaliCalendar
import com.example.domain.PricingEngine
import com.example.model.CurrencyUnit
import com.example.model.MarginMode
import com.example.model.PricingInput
import com.example.model.PricingValidationError
import com.example.model.SaleRecord
import com.example.model.SaleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PricingEngineTest {

    @Test
    fun percentageFreightAndFixedMargin_calculatesCashAnd17PercentInstallmentPrice() {
        val input = PricingInput(
            purchasePriceText = "10000000",
            freightPercentText = "5", // 5% of 10,000,000 = 500,000
            marginText = "1500000",
            marginMode = MarginMode.FIXED_AMOUNT,
            installmentRatePercent = 17.0,
            installmentMonths = 6
        )

        val result = PricingEngine.calculate(input)

        assertTrue(result.isValid)
        assertNull(result.validationError)
        assertEquals(5.0, result.freightPercent, 0.001)
        assertEquals(500_000.0, result.freightCost, 0.01)
        assertEquals(10_500_000.0, result.totalCost, 0.01)
        assertEquals(1_500_000.0, result.marginAmount, 0.01)
        assertEquals(12_000_000.0, result.cashPrice, 0.01)
        assertEquals(2_040_000.0, result.installmentMarkupAmount, 0.01)
        assertEquals(14_040_000.0, result.installmentPrice, 0.01)
        assertEquals(2_340_000.0, result.monthlyInstallment, 0.01)
    }

    @Test
    fun markupPercent_withFreightPercent_calculatesCorrectly() {
        val input = PricingInput(
            purchasePriceText = "2000000",
            freightPercentText = "10", // 200,000 freight -> 2,200,000 total cost
            marginText = "20", // 440,000 margin -> 2,640,000 cash
            marginMode = MarginMode.MARKUP_PERCENT,
            installmentRatePercent = 17.0,
            installmentMonths = 4
        )

        val result = PricingEngine.calculate(input)

        assertTrue(result.isValid)
        assertEquals(200_000.0, result.freightCost, 0.01)
        assertEquals(2_200_000.0, result.totalCost, 0.01)
        assertEquals(440_000.0, result.marginAmount, 0.01)
        assertEquals(2_640_000.0, result.cashPrice, 0.01)
        assertEquals(3_088_800.0, result.installmentPrice, 0.01)
        assertEquals(772_200.0, result.monthlyInstallment, 0.01)
    }

    @Test
    fun grossMarginPercent_calculatesExactSalePrice() {
        val input = PricingInput(
            purchasePriceText = "800000",
            freightPercentText = "",
            marginText = "20",
            marginMode = MarginMode.GROSS_MARGIN_PERCENT,
            installmentRatePercent = 17.0
        )

        val result = PricingEngine.calculate(input)

        assertTrue(result.isValid)
        assertEquals(1_000_000.0, result.cashPrice, 0.01)
        assertEquals(200_000.0, result.marginAmount, 0.01)
        assertEquals(1_170_000.0, result.installmentPrice, 0.01)
    }

    @Test
    fun grossMargin100OrAbove_returnsValidationError() {
        val input = PricingInput(
            purchasePriceText = "1000000",
            marginText = "100",
            marginMode = MarginMode.GROSS_MARGIN_PERCENT
        )

        val result = PricingEngine.calculate(input)

        assertFalse(result.isValid)
        assertEquals(PricingValidationError.GROSS_MARGIN_TOO_HIGH, result.validationError)
    }

    @Test
    fun downPayment_reducesRemainingInstallmentFor4Installments() {
        val input = PricingInput(
            purchasePriceText = "10000000",
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPaymentText = "1700000"
        )
        val result = PricingEngine.calculate(input)
        assertEquals(11_700_000.0, result.installmentPrice, 0.01)
        assertEquals(10_000_000.0, result.remainingInstallmentAmount, 0.01)
        assertEquals(2_500_000.0, result.monthlyInstallment, 0.01)
    }

    @Test
    fun groupSalesByDate_computesDailyTotalsAndProfitAccurately() {
        val sale1 = SaleRecord(
            id = 1L,
            productName = "کالای الف",
            saleDate = "1405/09/13",
            quantity = 2,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 1_000_000.0,
            freightPercent = 5.0,
            unitFreightCost = 50_000.0,
            unitTotalCost = 1_050_000.0,
            unitMarginAmount = 450_000.0,
            unitCashPrice = 1_500_000.0,
            unitInstallmentPrice = 1_755_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0
        )
        val sale2 = SaleRecord(
            id = 2L,
            productName = "کالای ب",
            saleDate = "1405/09/13",
            quantity = 1,
            saleType = SaleType.INSTALLMENT,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 2_000_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 2_000_000.0,
            unitMarginAmount = 500_000.0,
            unitCashPrice = 2_500_000.0,
            unitInstallmentPrice = 2_925_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 6,
            downPayment = 0.0
        )
        val sale3 = SaleRecord(
            id = 3L,
            productName = "کالای ج",
            saleDate = "1405/09/12",
            quantity = 3,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 500_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 500_000.0,
            unitMarginAmount = 100_000.0,
            unitCashPrice = 600_000.0,
            unitInstallmentPrice = 702_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0
        )

        val groups = PricingEngine.groupSalesByDate(listOf(sale1, sale2, sale3))
        assertEquals(2, groups.size)
        // Newest date first
        val day13 = groups[0]
        assertEquals("1405/09/13", day13.saleDate)
        assertEquals(3, day13.totalUnitsSold)
        val summary13 = day13.summariesByCurrency.first()
        // sale1 total = 3,000,000 (cost 2,100,000, profit 900,000)
        // sale2 total = 2,925,000 (cost 2,000,000, profit 925,000)
        assertEquals(5_925_000.0, summary13.totalRevenue, 0.01)
        assertEquals(4_100_000.0, summary13.totalCost, 0.01)
        assertEquals(1_825_000.0, summary13.totalProfit, 0.01)

        val day12 = groups[1]
        assertEquals("1405/09/12", day12.saleDate)
        assertEquals(3, day12.totalUnitsSold)
        assertEquals(1_800_000.0, day12.summariesByCurrency.first().totalRevenue, 0.01)
        assertEquals(300_000.0, day12.summariesByCurrency.first().totalProfit, 0.01)
    }

    @Test
    fun jalaliCalendar_convertsKnownDateAccurately() {
        // 2024-03-20 is Nowruz 1403/01/01
        val nowruz = JalaliCalendar.gregorianToJalali(2024, 3, 20)
        assertEquals("1403/01/01", nowruz.toIsoLikeString())

        // Round-trip shift & range
        assertEquals("1403/01/02", JalaliCalendar.shiftDays("1403/01/01", 1))
        assertEquals("1402/12/29", JalaliCalendar.shiftDays("1403/01/01", -1))
        val days = JalaliCalendar.dateRangeDaysIso("1403/01/01", "1403/01/04")
        assertEquals(listOf("1403/01/01", "1403/01/02", "1403/01/03", "1403/01/04"), days)
    }

    @Test
    fun buildDashboardReport_filtersDailyWeeklyMonthlyAndCustomRanges() {
        val today = "1405/09/14"
        val twoDaysAgo = JalaliCalendar.shiftDays(today, -2)
        val fifteenDaysAgo = JalaliCalendar.shiftDays(today, -15)

        val saleToday = SaleRecord(
            id = 1L,
            productName = "کالای ۱",
            saleDate = today,
            saleTime = "10:15",
            quantity = 2,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 1_000_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 1_000_000.0,
            unitMarginAmount = 250_000.0,
            unitCashPrice = 1_250_000.0,
            unitInstallmentPrice = 1_462_500.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0
        )
        val saleWeek = saleToday.copy(
            id = 2L,
            productName = "کالای ۲",
            saleDate = twoDaysAgo,
            saleTime = "16:40",
            quantity = 1
        )
        val saleMonth = saleToday.copy(
            id = 3L,
            productName = "کالای ۳",
            saleDate = fifteenDaysAgo,
            saleTime = "18:05",
            quantity = 3
        )
        val allSales = listOf(saleToday, saleWeek, saleMonth)

        val daily = PricingEngine.buildDashboardReport(
            sales = allSales,
            period = com.example.model.DashboardPeriod.DAILY,
            customStartDate = today,
            customEndDate = today,
            preferredCurrency = CurrencyUnit.TOMAN,
            usePersianDigits = false,
            referenceTodayIso = today
        )
        assertEquals(2_500_000.0, daily.summary.totalRevenue, 0.01)
        assertEquals(500_000.0, daily.summary.totalProfit, 0.01)
        assertEquals(5, daily.chartPoints.size) // 5 single-day time windows

        val weekly = PricingEngine.buildDashboardReport(
            sales = allSales,
            period = com.example.model.DashboardPeriod.WEEKLY,
            customStartDate = today,
            customEndDate = today,
            preferredCurrency = CurrencyUnit.TOMAN,
            usePersianDigits = false,
            referenceTodayIso = today
        )
        assertEquals(3_750_000.0, weekly.summary.totalRevenue, 0.01)
        assertEquals(750_000.0, weekly.summary.totalProfit, 0.01)
        assertEquals(7, weekly.chartPoints.size)

        val monthly = PricingEngine.buildDashboardReport(
            sales = allSales,
            period = com.example.model.DashboardPeriod.MONTHLY,
            customStartDate = today,
            customEndDate = today,
            preferredCurrency = CurrencyUnit.TOMAN,
            usePersianDigits = false,
            referenceTodayIso = today
        )
        assertEquals(7_500_000.0, monthly.summary.totalRevenue, 0.01)
        assertEquals(1_500_000.0, monthly.summary.totalProfit, 0.01)

        val customSingleDay = PricingEngine.buildDashboardReport(
            sales = allSales,
            period = com.example.model.DashboardPeriod.CUSTOM,
            customStartDate = twoDaysAgo,
            customEndDate = twoDaysAgo,
            preferredCurrency = CurrencyUnit.TOMAN,
            usePersianDigits = false,
            referenceTodayIso = today
        )
        assertEquals(1_250_000.0, customSingleDay.summary.totalRevenue, 0.01)
        assertEquals(250_000.0, customSingleDay.summary.totalProfit, 0.01)
    }

    @Test
    fun computeDiscountAmount_handlesFixedPercentAndClamping() {
        val fixed = PricingEngine.computeDiscountAmount(
            subtotal = 1_000_000.0,
            mode = com.example.model.DiscountMode.FIXED_AMOUNT,
            rawInput = 150_000.0
        )
        assertEquals(150_000.0, fixed, 0.01)

        val fixedClamped = PricingEngine.computeDiscountAmount(
            subtotal = 500_000.0,
            mode = com.example.model.DiscountMode.FIXED_AMOUNT,
            rawInput = 900_000.0
        )
        assertEquals(500_000.0, fixedClamped, 0.01)

        val percent = PricingEngine.computeDiscountAmount(
            subtotal = 2_000_000.0,
            mode = com.example.model.DiscountMode.PERCENT,
            rawInput = 12.5
        )
        assertEquals(250_000.0, percent, 0.01)

        val percentClamped = PricingEngine.computeDiscountAmount(
            subtotal = 2_000_000.0,
            mode = com.example.model.DiscountMode.PERCENT,
            rawInput = 150.0
        )
        assertEquals(2_000_000.0, percentClamped, 0.01)
    }

    @Test
    fun computeWarehouseValuation_sumsBuyCostSellAndPotentialProfit() {
        val item1 = com.example.model.WarehouseItem(
            id = 1L,
            name = "موبایل",
            category = "دیجیتال",
            purchaseDate = "1405/09/01",
            purchasePrice = 10_000_000.0,
            freightPercent = 5.0,
            unitFreightCost = 500_000.0,
            unitTotalCost = 10_500_000.0,
            unitMarginAmount = 1_500_000.0,
            cashPrice = 12_000_000.0,
            installmentPrice = 14_040_000.0,
            marginMode = MarginMode.FIXED_AMOUNT,
            currency = CurrencyUnit.TOMAN,
            stockQuantity = 3
        )
        val item2 = com.example.model.WarehouseItem(
            id = 2L,
            name = "کابل",
            category = "لوازم جانبی",
            purchaseDate = "1405/09/02",
            purchasePrice = 200_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 200_000.0,
            unitMarginAmount = 100_000.0,
            cashPrice = 300_000.0,
            installmentPrice = 351_000.0,
            marginMode = MarginMode.FIXED_AMOUNT,
            currency = CurrencyUnit.TOMAN,
            stockQuantity = 10
        )

        val valuation = PricingEngine.computeWarehouseValuation(listOf(item1, item2), CurrencyUnit.TOMAN)
        assertEquals(2, valuation.productCount)
        assertEquals(13, valuation.totalUnits)
        assertEquals(32_000_000.0, valuation.totalBuyValue, 0.01)
        assertEquals(33_500_000.0, valuation.totalCostValue, 0.01)
        assertEquals(39_000_000.0, valuation.totalSellValue, 0.01)
        assertEquals(5_500_000.0, valuation.potentialProfit, 0.01)
    }

    @Test
    fun buildCustomerStats_computesPurchasesDiscountsDebtAndInvoiceCount() {
        val customer = com.example.model.Customer(
            id = 7L,
            name = "علی رضایی",
            phone = "09120000000",
            manualDebtPaid = 200_000.0
        )
        val line1 = SaleRecord(
            id = 1L,
            invoiceId = "INV-100",
            customerId = 7L,
            customerName = "علی رضایی",
            productName = "کالای الف",
            saleDate = "1405/09/14",
            saleTime = "11:00",
            quantity = 1,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 800_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 800_000.0,
            unitMarginAmount = 200_000.0,
            unitCashPrice = 1_000_000.0,
            unitInstallmentPrice = 1_170_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0,
            discountAmount = 100_000.0,
            paymentMethod = com.example.model.PaymentMethod.SPLIT,
            cashPaidAmount = 400_000.0,
            nonCashPaidAmount = 500_000.0,
            debtAmount = 500_000.0
        )
        val line2 = line1.copy(
            id = 2L,
            invoiceId = "INV-100",
            productName = "کالای ب",
            discountAmount = 50_000.0,
            cashPaidAmount = 950_000.0,
            nonCashPaidAmount = 0.0,
            debtAmount = 0.0
        )
        val statsList = PricingEngine.buildCustomerStats(
            customers = listOf(customer),
            sales = listOf(line1, line2),
            defaultCurrency = CurrencyUnit.TOMAN
        )
        assertEquals(1, statsList.size)
        val stats = statsList.first()
        assertEquals(1, stats.purchaseCount) // both lines share INV-100
        assertEquals(1_850_000.0, stats.totalPurchases, 0.01) // 900k + 950k
        assertEquals(150_000.0, stats.totalDiscounts, 0.01)
        assertEquals(300_000.0, stats.totalDebt, 0.01) // 500k debt - 200k manualDebtPaid
    }

    @Test
    fun jalaliCalendar_monthLengthsLeapYearAndWeekdayAreAccurate() {
        assertEquals(31, JalaliCalendar.daysInJalaliMonth(1403, 1))
        assertEquals(30, JalaliCalendar.daysInJalaliMonth(1403, 7))
        assertTrue(JalaliCalendar.isJalaliLeapYear(1403))
        assertEquals(30, JalaliCalendar.daysInJalaliMonth(1403, 12))
        assertFalse(JalaliCalendar.isJalaliLeapYear(1404))
        assertEquals(29, JalaliCalendar.daysInJalaliMonth(1404, 12))

        // 1403/01/01 was Wednesday (2024-03-20), Persian weekday index = 4 (ش=0, ی=1, د=2, س=3, چ=4)
        assertEquals(4, JalaliCalendar.firstDayOfWeekPersian(1403, 1))
        assertEquals(1404 to 1, JalaliCalendar.addMonths(1403, 12, 1))
        assertEquals(1402 to 12, JalaliCalendar.addMonths(1403, 1, -1))

        // Exact signed day differences
        assertEquals(30, JalaliCalendar.daysBetween("1405/01/01", JalaliCalendar.shiftDays("1405/01/01", 30)))
        assertEquals(0, JalaliCalendar.daysBetween("1405/09/14", "1405/09/14"))
        assertEquals(-5, JalaliCalendar.daysBetween("1405/09/14", JalaliCalendar.shiftDays("1405/09/14", -5)))
    }

    @Test
    fun computeDashboardDebtSummary_separatesReceivablesPayablesOverdueAndUpcoming() {
        val today = "1405/09/14"
        val overdueItem = com.example.model.WarehouseItem(
            id = 1L,
            name = "کالای سررسید شده",
            supplierName = "تأمین‌کننده الف",
            purchaseDate = "1405/08/01",
            purchasePrice = 1_000_000.0,
            stockQuantity = 2,
            currency = CurrencyUnit.TOMAN,
            purchasePaymentType = com.example.model.PurchasePaymentType.CREDIT,
            creditDurationDays = 30,
            dueDate = "1405/09/10", // before today -> overdue
            creditAmount = 5_000_000.0, // original 5 units bought on credit, even if 3 were sold
            isSupplierSettled = false
        )
        val dueTodayItem = com.example.model.WarehouseItem(
            id = 2L,
            name = "کالای سررسید امروز",
            supplierName = "تأمین‌کننده ب",
            purchaseDate = "1405/08/14",
            purchasePrice = 1_500_000.0,
            stockQuantity = 2,
            currency = CurrencyUnit.TOMAN,
            purchasePaymentType = com.example.model.PurchasePaymentType.CREDIT,
            creditDurationDays = 30,
            dueDate = today, // due today -> overdue / due
            creditAmount = 3_000_000.0,
            isSupplierSettled = false
        )
        val upcomingItem = com.example.model.WarehouseItem(
            id = 3L,
            name = "کالای در راه",
            supplierName = "تأمین‌کننده ج",
            purchaseDate = "1405/09/10",
            purchasePrice = 2_000_000.0,
            stockQuantity = 2,
            currency = CurrencyUnit.TOMAN,
            purchasePaymentType = com.example.model.PurchasePaymentType.CREDIT,
            creditDurationDays = 45,
            dueDate = "1405/10/25", // after today -> upcoming
            creditAmount = 4_000_000.0,
            isSupplierSettled = false
        )
        val settledItem = upcomingItem.copy(
            id = 4L,
            name = "تسویه شده",
            creditAmount = 9_000_000.0,
            isSupplierSettled = true
        )
        val cashItem = upcomingItem.copy(
            id = 5L,
            name = "خرید نقدی",
            purchasePaymentType = com.example.model.PurchasePaymentType.CASH,
            creditAmount = 0.0
        )

        val customer = com.example.model.Customer(
            id = 10L,
            name = "مشتری بدهکار",
            manualDebtPaid = 100_000.0
        )
        val creditSale = SaleRecord(
            id = 100L,
            invoiceId = "INV-1",
            customerId = 10L,
            customerName = "مشتری بدهکار",
            productName = "کالا",
            saleDate = today,
            saleTime = "12:00",
            quantity = 1,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 500_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 500_000.0,
            unitMarginAmount = 200_000.0,
            unitCashPrice = 700_000.0,
            unitInstallmentPrice = 819_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0,
            paymentMethod = com.example.model.PaymentMethod.NON_CASH,
            cashPaidAmount = 0.0,
            nonCashPaidAmount = 700_000.0,
            debtAmount = 700_000.0
        )

        val summary = PricingEngine.computeDashboardDebtSummary(
            warehouseItems = listOf(overdueItem, dueTodayItem, upcomingItem, settledItem, cashItem),
            customers = listOf(customer),
            sales = listOf(creditSale),
            defaultCurrency = CurrencyUnit.TOMAN,
            referenceTodayIso = today
        )

        assertEquals(600_000.0, summary.totalReceivables, 0.01) // 700k - 100k paid
        assertEquals(1, summary.receivableCustomerCount)
        assertEquals(8_000_000.0, summary.overduePayables, 0.01) // 5M + 3M
        assertEquals(2, summary.overdueCount)
        assertEquals(4_000_000.0, summary.upcomingPayables, 0.01) // 4M
        assertEquals(1, summary.upcomingCount)
        assertEquals(12_000_000.0, summary.totalPayables, 0.01)
        assertEquals(3, summary.payableCount)
    }

    @Test
    fun defaultPaymentGateways_containsAllTenRequiredPersianGateways() {
        val names = com.example.model.PaymentGateway.DEFAULT_GATEWAYS.map { it.name }
        assertEquals(10, names.size)
        val expected = listOf(
            "پوز فروشگاه",
            "نقدی",
            "بن کارت",
            "کارت به کارت",
            "زیبال",
            "زرین پال",
            "ترب پی",
            "دیجی پی",
            "اسنپ پی",
            "آقای پرداخت"
        )
        expected.forEach { gatewayName ->
            assertTrue("Expected gateway $gatewayName to be present", gatewayName in names)
        }
    }

    @Test
    fun gatewayFee_deductsFromSaleProfitAndAggregatesInDashboardAndSummaries() {
        val today = "1405/09/14"
        val saleWithFee = SaleRecord(
            id = 1L,
            productName = "کالای درگاه‌دار",
            saleDate = today,
            saleTime = "14:00",
            quantity = 2,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 1_000_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 1_000_000.0,
            unitMarginAmount = 500_000.0,
            unitCashPrice = 1_500_000.0,
            unitInstallmentPrice = 1_755_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0,
            paymentGatewayId = "snapppay",
            paymentGatewayName = "اسنپ پی",
            gatewayFeePercent = 3.5,
            gatewayFeeAmount = 105_000.0 // 3.5% of 3,000,000
        )
        val saleCashNoFee = SaleRecord(
            id = 2L,
            productName = "کالای نقدی",
            saleDate = today,
            saleTime = "15:30",
            quantity = 1,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 500_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 500_000.0,
            unitMarginAmount = 200_000.0,
            unitCashPrice = 700_000.0,
            unitInstallmentPrice = 819_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0,
            paymentGatewayId = "cash",
            paymentGatewayName = "نقدی",
            gatewayFeePercent = 0.0,
            gatewayFeeAmount = 0.0
        )

        // Gross profit on saleWithFee = 3,000,000 - 2,000,000 = 1,000,000 -> minus 105,000 fee = 895,000
        assertEquals(895_000.0, saleWithFee.totalProfit, 0.01)
        assertEquals(200_000.0, saleCashNoFee.totalProfit, 0.01)

        val summaries = PricingEngine.summarizeSalesByCurrency(listOf(saleWithFee, saleCashNoFee))
        assertEquals(1, summaries.size)
        val summary = summaries.first()
        assertEquals(3_700_000.0, summary.totalRevenue, 0.01)
        assertEquals(2_500_000.0, summary.totalCost, 0.01)
        assertEquals(105_000.0, summary.totalGatewayFees, 0.01)
        assertEquals(1_095_000.0, summary.totalProfit, 0.01)

        val report = PricingEngine.buildDashboardReport(
            sales = listOf(saleWithFee, saleCashNoFee),
            period = com.example.model.DashboardPeriod.DAILY,
            customStartDate = today,
            customEndDate = today,
            preferredCurrency = CurrencyUnit.TOMAN,
            usePersianDigits = false,
            referenceTodayIso = today
        )
        assertEquals(105_000.0, report.summary.totalGatewayFees, 0.01)
        assertEquals(1_095_000.0, report.summary.totalProfit, 0.01)
    }

    @Test
    fun defaultPosGridColumns_isTwoColumns() {
        val prefs = com.example.model.UserPreferences()
        assertEquals(2, prefs.posGridColumns)
    }

    @Test
    fun computeDashboardDebtSummary_includesOpenCreditPurchaseInvoices() {
        val today = "1405/09/14"
        val overdueInvoice = com.example.model.PurchaseInvoice(
            id = 11L,
            invoiceNumber = "PUR-1001",
            supplierId = 1L,
            supplierName = "پخش پارس",
            purchaseDate = "1405/08/10",
            currency = CurrencyUnit.TOMAN,
            paymentType = com.example.model.PurchasePaymentType.CREDIT,
            creditDurationDays = 30,
            dueDate = "1405/09/10",
            isSettled = false,
            items = listOf(
                com.example.model.PurchaseInvoiceLine(
                    warehouseItemId = 1L,
                    productName = "کالای عمده",
                    quantity = 10,
                    unitPurchasePrice = 500_000.0
                )
            )
        )
        val upcomingInvoice = overdueInvoice.copy(
            id = 12L,
            invoiceNumber = "PUR-1002",
            dueDate = "1405/10/10",
            items = listOf(
                com.example.model.PurchaseInvoiceLine(
                    warehouseItemId = 2L,
                    productName = "کالای جدید",
                    quantity = 5,
                    unitPurchasePrice = 400_000.0
                )
            )
        )
        val settledInvoice = upcomingInvoice.copy(
            id = 13L,
            invoiceNumber = "PUR-1003",
            isSettled = true
        )

        val summary = PricingEngine.computeDashboardDebtSummary(
            warehouseItems = emptyList(),
            customers = emptyList(),
            sales = emptyList(),
            defaultCurrency = CurrencyUnit.TOMAN,
            referenceTodayIso = today,
            purchaseInvoices = listOf(overdueInvoice, upcomingInvoice, settledInvoice)
        )

        assertEquals(5_000_000.0, summary.overduePayables, 0.01)
        assertEquals(1, summary.overdueCount)
        assertEquals(2_000_000.0, summary.upcomingPayables, 0.01)
        assertEquals(1, summary.upcomingCount)
        assertEquals(7_000_000.0, summary.totalPayables, 0.01)
        assertEquals(2, summary.payableCount)
    }

    @Test
    fun buildSupplierStats_mergesSavedAndVirtualSuppliersAndCalculatesOpenDebt() {
        val today = "1405/09/14"
        val savedSupplier = com.example.model.Supplier(
            id = 5L,
            name = "شرکت الف",
            phone = "02188000000",
            manualDebtPaid = 1_000_000.0
        )
        val creditInvoice = com.example.model.PurchaseInvoice(
            id = 21L,
            invoiceNumber = "PUR-2001",
            supplierId = 5L,
            supplierName = "شرکت الف",
            purchaseDate = "1405/08/10",
            currency = CurrencyUnit.TOMAN,
            paymentType = com.example.model.PurchasePaymentType.CREDIT,
            creditDurationDays = 30,
            dueDate = "1405/09/10",
            isSettled = false,
            items = listOf(
                com.example.model.PurchaseInvoiceLine(
                    warehouseItemId = 1L,
                    productName = "گوشی",
                    quantity = 2,
                    unitPurchasePrice = 2_000_000.0
                )
            )
        )
        val virtualWarehouseItem = com.example.model.WarehouseItem(
            id = 99L,
            name = "کالای متفرقه",
            supplierName = "تأمین‌کننده آزاد",
            purchaseDate = "1405/09/01",
            purchasePrice = 300_000.0,
            stockQuantity = 4,
            currency = CurrencyUnit.TOMAN,
            purchasePaymentType = com.example.model.PurchasePaymentType.CREDIT,
            creditDurationDays = 30,
            dueDate = "1405/10/01",
            creditAmount = 1_200_000.0,
            isSupplierSettled = false
        )

        val stats = PricingEngine.buildSupplierStats(
            suppliers = listOf(savedSupplier),
            purchaseInvoices = listOf(creditInvoice),
            warehouseItems = listOf(virtualWarehouseItem),
            defaultCurrency = CurrencyUnit.TOMAN,
            referenceTodayIso = today
        )

        assertEquals(2, stats.size)
        val alpha = stats.first { it.supplier.name == "شرکت الف" }
        assertFalse(alpha.isVirtual)
        assertEquals(1, alpha.purchaseCount)
        assertEquals(4_000_000.0, alpha.totalPurchases, 0.01)
        assertEquals(3_000_000.0, alpha.totalDebt, 0.01) // 4M - 1M manualDebtPaid
        assertEquals(3_000_000.0, alpha.overdueDebt, 0.01) // overdue reduced by 1M manualDebtPaid

        val virtualSup = stats.first { it.supplier.name == "تأمین‌کننده آزاد" }
        assertTrue(virtualSup.isVirtual)
        assertEquals(1_200_000.0, virtualSup.totalDebt, 0.01)
        assertEquals(0.0, virtualSup.overdueDebt, 0.01)
    }

    @Test
    fun themeModesAndAccentColors_haveExactCountAndSafeDefaults() {
        assertEquals(3, com.example.model.ThemeMode.entries.size)
        assertEquals(
            com.example.model.ThemeMode.LIGHT,
            com.example.model.ThemeMode.fromCode("SYSTEM")
        )
        assertEquals(
            com.example.model.ThemeMode.AMOLED_DARK,
            com.example.model.ThemeMode.fromCode("AMOLED_DARK")
        )

        assertEquals(9, com.example.model.AccentColor.entries.size)
        assertEquals(
            com.example.model.AccentColor.OBSIDIAN_BLACK,
            com.example.model.UserPreferences().accentColor
        )
        assertEquals(
            com.example.model.AccentColor.PURE_WHITE,
            com.example.model.AccentColor.fromCode("PURE_WHITE")
        )
        assertEquals(
            com.example.model.AccentColor.OBSIDIAN_BLACK,
            com.example.model.AccentColor.fromCode("UNKNOWN_LEGACY")
        )
    }

    @Test
    fun fundingRecord_computesInterestTotalRepaymentMonthlyAndRemaining() {
        val funding = com.example.model.FundingRecord(
            id = 1L,
            title = "وام توسعه فروشگاه",
            sourceType = com.example.model.FundingSourceType.LEGAL_ENTITY,
            principalAmount = 100_000_000.0,
            installmentMonths = 10,
            interestRatePercent = 20.0,
            paidInstallments = 3,
            receivedDate = "1405/09/01"
        )

        assertEquals(20_000_000.0, funding.interestAmount, 0.01)
        assertEquals(120_000_000.0, funding.totalRepaymentAmount, 0.01)
        assertEquals(12_000_000.0, funding.monthlyInstallmentAmount, 0.01)
        assertEquals(36_000_000.0, funding.paidAmount, 0.01)
        assertEquals(84_000_000.0, funding.remainingAmount, 0.01)
        assertEquals(7, funding.remainingInstallments)
        assertFalse(funding.isFullyPaid)

        val completed = funding.copy(paidInstallments = 10)
        assertTrue(completed.isFullyPaid)
        assertEquals(0.0, completed.remainingAmount, 0.01)
    }

    @Test
    fun dashboardChartPoints_includeCashInstallmentFeesAndTxCountSeries() {
        val today = "1405/09/14"
        val cashSale = SaleRecord(
            id = 1L,
            invoiceId = "INV-C1",
            productName = "کالای نقدی",
            saleDate = today,
            saleTime = "10:30",
            quantity = 1,
            saleType = SaleType.CASH,
            currency = CurrencyUnit.TOMAN,
            unitPurchasePrice = 1_000_000.0,
            freightPercent = 0.0,
            unitFreightCost = 0.0,
            unitTotalCost = 1_000_000.0,
            unitMarginAmount = 300_000.0,
            unitCashPrice = 1_300_000.0,
            unitInstallmentPrice = 1_521_000.0,
            installmentRatePercent = 17.0,
            installmentMonths = 4,
            downPayment = 0.0,
            gatewayFeeAmount = 30_000.0
        )
        val installmentSale = cashSale.copy(
            id = 2L,
            invoiceId = "INV-I1",
            productName = "کالای قسطی",
            saleTime = "11:00",
            saleType = SaleType.INSTALLMENT,
            gatewayFeeAmount = 20_000.0
        )

        val report = PricingEngine.buildDashboardReport(
            sales = listOf(cashSale, installmentSale),
            period = com.example.model.DashboardPeriod.DAILY,
            customStartDate = today,
            customEndDate = today,
            preferredCurrency = CurrencyUnit.TOMAN,
            usePersianDigits = false,
            referenceTodayIso = today
        )

        val totalCashOnChart = report.chartPoints.sumOf { it.cashRevenue }
        val totalInstOnChart = report.chartPoints.sumOf { it.installmentRevenue }
        val totalFeesOnChart = report.chartPoints.sumOf { it.gatewayFees }
        val totalTxCountOnChart = report.chartPoints.sumOf { it.transactionCount }

        assertEquals(1_300_000.0, totalCashOnChart, 0.01)
        assertEquals(1_521_000.0, totalInstOnChart, 0.01)
        assertEquals(50_000.0, totalFeesOnChart, 0.01)
        assertEquals(2, totalTxCountOnChart)
    }

    @Test
    fun roundAmount_respectsEnabledFlagStepAndHalfUpRounding() {
        assertEquals(123_456.0, PricingEngine.roundAmount(123_456.0, enabled = false, multiple = 1000L), 0.01)
        assertEquals(123_456.0, PricingEngine.roundAmount(123_456.0, enabled = true, multiple = 1L), 0.01)
        assertEquals(0.0, PricingEngine.roundAmount(0.0, enabled = true, multiple = 1000L), 0.01)

        assertEquals(123_000.0, PricingEngine.roundAmount(123_499.0, enabled = true, multiple = 1000L), 0.01)
        assertEquals(124_000.0, PricingEngine.roundAmount(123_500.0, enabled = true, multiple = 1000L), 0.01)
        assertEquals(125_000.0, PricingEngine.roundAmount(123_000.0, enabled = true, multiple = 5000L), 0.01)
        assertEquals(130_000.0, PricingEngine.roundAmount(126_000.0, enabled = true, multiple = 10000L), 0.01)
    }

    @Test
    fun calculate_withRoundingEnabled_roundsCashAndInstallmentPricesAndRecomputesMargins() {
        val result = PricingEngine.calculate(
            PricingInput(
                purchasePriceText = "101230",
                freightPercentText = "0",
                marginMode = MarginMode.MARKUP_PERCENT,
                marginText = "15",
                installmentRatePercent = 12.0,
                installmentMonths = 4,
                roundingEnabled = true,
                roundingMultiple = 5000L
            )
        )

        // rawCash = 101_230 * 1.15 = 116_414.5 -> rounded to 5_000 = 115_000
        assertEquals(115_000.0, result.cashPrice, 0.01)
        assertEquals(13_770.0, result.marginAmount, 0.01)
        // rawInstallment = 115_000 * 1.12 = 128_800 -> rounded to 5_000 = 130_000
        assertEquals(130_000.0, result.installmentPrice, 0.01)
        assertEquals(15_000.0, result.installmentMarkupAmount, 0.01)
    }

    @Test
    fun analyzeDirectCashPrice_handlesProfitAndLossCases() {
        val profitAnalysis = PricingEngine.analyzeDirectCashPrice(
            totalCost = 1_000_000.0,
            targetCashPrice = 1_250_000.0
        )
        assertEquals(250_000.0, profitAnalysis.marginAmount, 0.01)
        assertEquals(25.0, profitAnalysis.markupPercentOnCost, 0.01)
        assertEquals(20.0, profitAnalysis.grossMarginPercentOnSale, 0.01)

        val lossAnalysis = PricingEngine.analyzeDirectCashPrice(
            totalCost = 1_000_000.0,
            targetCashPrice = 800_000.0
        )
        assertEquals(-200_000.0, lossAnalysis.marginAmount, 0.01)
        assertEquals(-20.0, lossAnalysis.markupPercentOnCost, 0.01)
        assertEquals(-25.0, lossAnalysis.grossMarginPercentOnSale, 0.01)
    }

    @Test
    fun analyzeManualInstallmentPrice_and_resolveInstallmentPrice_behaveAccurately() {
        val instAnalysis = PricingEngine.analyzeManualInstallmentPrice(
            cashPrice = 1_200_000.0,
            totalCost = 1_000_000.0,
            targetInstallmentPrice = 1_500_000.0
        )
        assertEquals(300_000.0, instAnalysis.profitOverCashAmount, 0.01)
        assertEquals(25.0, instAnalysis.markupOverCashPercent, 0.01)
        assertEquals(500_000.0, instAnalysis.profitOverCostAmount, 0.01)
        assertEquals(50.0, instAnalysis.markupOverCostPercent, 0.01)

        val autoItem = com.example.model.WarehouseItem(
            id = 1L,
            name = "تست خودکار",
            purchaseDate = "1405/09/14",
            purchasePrice = 1_000_000.0,
            unitTotalCost = 1_000_000.0,
            cashPrice = 1_234_000.0,
            installmentRatePercent = 15.0,
            isManualInstallmentPrice = false,
            installmentPrice = 0.0
        )
        // 1_234_000 * 1.15 = 1_419_100 -> rounded to 1_000 = 1_419_000
        assertEquals(
            1_419_000.0,
            PricingEngine.resolveInstallmentPrice(
                item = autoItem,
                defaultRatePercent = 15.0,
                roundingEnabled = true,
                roundingMultiple = 1000L
            ),
            0.01
        )

        val manualItem = autoItem.copy(
            isManualInstallmentPrice = true,
            installmentPrice = 1_475_250.0
        )
        assertEquals(
            1_475_250.0,
            PricingEngine.resolveInstallmentPrice(
                item = manualItem,
                defaultRatePercent = 15.0,
                roundingEnabled = true,
                roundingMultiple = 1000L
            ),
            0.01
        )
    }
}
