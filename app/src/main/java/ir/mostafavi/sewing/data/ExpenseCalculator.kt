package ir.mostafavi.sewing.data

/** Pure summaries for recorded workshop expenses and dated cash movements. */
object ExpenseCalculator {
    const val FIXED = "ثابت"
    const val VARIABLE = "متغیر"

    data class MonthlyCashSummary(
        val month: String,
        val received: Long,
        val fixedExpenses: Long,
        val variableExpenses: Long,
        val repairReceived: Long = 0L,
        val repairExpenses: Long = 0L
    ) {
        val totalReceived: Long get() = safeAdd(received, repairReceived)
        val totalExpenses: Long get() = safeAdd(safeAdd(fixedExpenses, variableExpenses), repairExpenses)
        val netCash: Long get() = safeSubtract(totalReceived, totalExpenses)
    }

    fun total(expenses: List<Expense>): Long = safeSum(expenses.map { it.amountToman })

    fun totalByType(expenses: List<Expense>, type: String): Long = safeSum(
        expenses.filter { normalizeType(it.expenseType) == type }.map { it.amountToman }
    )

    fun normalizeType(type: String): String = if (type == FIXED) FIXED else VARIABLE

    fun byMonth(expenses: List<Expense>): Map<String, Long> = expenses
        .mapNotNull { expense -> JalaliDate.normalize(expense.expenseDateJalali)?.let { it.substring(0, 7) to expense.amountToman } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, amounts) -> safeSum(amounts) }

    fun byCategory(expenses: List<Expense>): Map<String, Long> = expenses
        .groupBy { it.category.ifBlank { "سایر" } }
        .mapValues { (_, rows) -> safeSum(rows.map { it.amountToman }) }

    fun monthlyCashSummary(
        payments: List<Payment>,
        expenses: List<Expense>,
        repairPayments: List<RepairPayment> = emptyList(),
        repairExpenses: List<RepairExpense> = emptyList()
    ): List<MonthlyCashSummary> {
        val receivedByMonth = payments.mapNotNull { p ->
            JalaliDate.normalize(p.paymentDateJalali)?.let { it.substring(0, 7) to p.amountToman }
        }.groupBy({ it.first }, { it.second }).mapValues { safeSum(it.value) }
        val repairReceivedByMonth = repairPayments.mapNotNull { p ->
            JalaliDate.normalize(p.paymentDateJalali)?.let { it.substring(0, 7) to p.amountToman }
        }.groupBy({ it.first }, { it.second }).mapValues { safeSum(it.value) }
        val fixedByMonth = expenses.filter { normalizeType(it.expenseType) == FIXED }.mapNotNull { e ->
            JalaliDate.normalize(e.expenseDateJalali)?.let { it.substring(0, 7) to e.amountToman }
        }.groupBy({ it.first }, { it.second }).mapValues { safeSum(it.value) }
        val variableByMonth = expenses.filter { normalizeType(it.expenseType) == VARIABLE }.mapNotNull { e ->
            JalaliDate.normalize(e.expenseDateJalali)?.let { it.substring(0, 7) to e.amountToman }
        }.groupBy({ it.first }, { it.second }).mapValues { safeSum(it.value) }
        val repairExpensesByMonth = repairExpenses.mapNotNull { e ->
            JalaliDate.normalize(e.expenseDateJalali)?.let { it.substring(0, 7) to e.amountToman }
        }.groupBy({ it.first }, { it.second }).mapValues { safeSum(it.value) }

        return (receivedByMonth.keys + repairReceivedByMonth.keys + fixedByMonth.keys + variableByMonth.keys + repairExpensesByMonth.keys)
            .sortedDescending()
            .map { month ->
                MonthlyCashSummary(
                    month = month,
                    received = receivedByMonth[month] ?: 0L,
                    fixedExpenses = fixedByMonth[month] ?: 0L,
                    variableExpenses = variableByMonth[month] ?: 0L,
                    repairReceived = repairReceivedByMonth[month] ?: 0L,
                    repairExpenses = repairExpensesByMonth[month] ?: 0L
                )
            }
    }

    fun netCashAfterExpenses(
        payments: List<Payment>,
        expenses: List<Expense>,
        repairPayments: List<RepairPayment> = emptyList(),
        repairExpenses: List<RepairExpense> = emptyList()
    ): Long {
        val received = safeAdd(safeSum(payments.map { it.amountToman }), safeSum(repairPayments.map { it.amountToman }))
        val spent = safeAdd(total(expenses), safeSum(repairExpenses.map { it.amountToman }))
        return safeSubtract(received, spent)
    }

    private fun safeSum(values: Iterable<Long>): Long = values.fold(0L, ::safeAdd)

    private fun safeAdd(left: Long, right: Long): Long = try {
        Math.addExact(left, right)
    } catch (_: ArithmeticException) {
        if (right >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
    }

    private fun safeSubtract(left: Long, right: Long): Long = try {
        Math.subtractExact(left, right)
    } catch (_: ArithmeticException) {
        if (right < 0L) Long.MAX_VALUE else Long.MIN_VALUE
    }
}
