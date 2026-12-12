package ir.mostafavi.sewing.data

/** Read-only audit of cross-record consistency and common data-entry mistakes. */
enum class AuditSeverity { ERROR, WARNING }

data class DataIntegrityIssue(
    val code: String,
    val severity: AuditSeverity,
    val message: String,
    val recordType: String,
    val recordId: Long
)

object DataIntegrityAudit {
    fun inspect(
        customers: List<Customer>,
        orders: List<SewingOrder>,
        garments: List<Garment>,
        payments: List<Payment>,
        expenses: List<Expense> = emptyList(),
        repairs: List<RepairOrder> = emptyList(),
        repairPayments: List<RepairPayment> = emptyList(),
        repairExpenses: List<RepairExpense> = emptyList(),
        customerMeasurements: List<CustomerMeasurement> = emptyList(),
        orderMeasurementSnapshots: List<OrderMeasurementSnapshot> = emptyList(),
        garmentCorrections: List<GarmentCorrection> = emptyList(),
        orderHistory: List<OrderChangeHistory> = emptyList(),
        paymentHistory: List<PaymentHistory> = emptyList(),
        repairPaymentHistory: List<RepairPaymentHistory> = emptyList(),
        stageHistory: List<GarmentStageHistory> = emptyList()
    ): List<DataIntegrityIssue> {
        val issues = mutableListOf<DataIntegrityIssue>()
        val customerIds = customers.mapTo(mutableSetOf()) { it.id }
        val orderById = orders.associateBy { it.id }

        customers.filter { it.fullName.isBlank() }.forEach {
            issues += issue("customer_name_blank", AuditSeverity.ERROR, "نام مشتری خالی است.", "مشتری", it.id)
        }
        customers.filter { it.phone.isNotBlank() }
            .groupBy { normalizePhone(it.phone) }
            .filterKeys { it.isNotBlank() }
            .filterValues { it.size > 1 }
            .values.flatten().forEach {
                issues += issue("duplicate_customer_phone", AuditSeverity.WARNING, "شماره تماس این مشتری برای بیش از یک پرونده ثبت شده است؛ تطبیق دستی لازم است.", "مشتری", it.id)
            }

        orders.forEach { order ->
            if (order.customerId !in customerIds) {
                issues += issue("order_customer_missing", AuditSeverity.ERROR, "مشتری مرتبط با این سفارش پیدا نشد.", "سفارش", order.id)
            }
            if (order.title.isBlank()) {
                issues += issue("order_title_blank", AuditSeverity.ERROR, "عنوان سفارش خالی است.", "سفارش", order.id)
            }
            if (order.wageToman < 0) {
                issues += issue("negative_order_wage", AuditSeverity.ERROR, "اجرت سفارش منفی ثبت شده است.", "سفارش", order.id)
            }
            if (order.dueDateJalali.isNotBlank() && JalaliDate.normalize(order.dueDateJalali) == null) {
                issues += issue("invalid_order_due_date", AuditSeverity.WARNING, "موعد تحویل، تاریخ شمسی معتبر نیست.", "سفارش", order.id)
            }
        }

        garments.forEach { garment ->
            if (garment.orderId !in orderById) {
                issues += issue("garment_order_missing", AuditSeverity.ERROR, "سفارش مرتبط با این لباس پیدا نشد.", "لباس", garment.id)
            }
            if (garment.garmentName.isBlank()) {
                issues += issue("garment_name_blank", AuditSeverity.ERROR, "نام لباس خالی است.", "لباس", garment.id)
            }
        }

        expenses.forEach { expense ->
            if (expense.title.isBlank()) {
                issues += issue("expense_title_blank", AuditSeverity.ERROR, "عنوان هزینه خالی است.", "هزینه", expense.id)
            }
            if (expense.amountToman <= 0) {
                issues += issue("invalid_expense_amount", AuditSeverity.ERROR, "مبلغ هزینه باید بیشتر از صفر باشد.", "هزینه", expense.id)
            }
            if (expense.expenseType !in setOf(ExpenseCalculator.FIXED, ExpenseCalculator.VARIABLE)) {
                issues += issue("invalid_expense_type", AuditSeverity.WARNING, "نوع هزینه نامعتبر است؛ در گزارش به‌عنوان متغیر محاسبه می‌شود.", "هزینه", expense.id)
            }
            if (JalaliDate.normalize(expense.expenseDateJalali) == null) {
                issues += issue("invalid_expense_date", AuditSeverity.WARNING, "تاریخ هزینه، تاریخ شمسی معتبر نیست.", "هزینه", expense.id)
            }
        }

        payments.forEach { payment ->
            if (payment.orderId !in orderById) {
                issues += issue("payment_order_missing", AuditSeverity.ERROR, "سفارش مرتبط با این پرداخت پیدا نشد.", "پرداخت", payment.id)
            }
            if (payment.amountToman <= 0) {
                issues += issue("invalid_payment_amount", AuditSeverity.ERROR, "مبلغ پرداخت باید بیشتر از صفر باشد.", "پرداخت", payment.id)
            }
            if (JalaliDate.normalize(payment.paymentDateJalali) == null) {
                issues += issue("invalid_payment_date", AuditSeverity.WARNING, "تاریخ پرداخت، تاریخ شمسی معتبر نیست.", "پرداخت", payment.id)
            }
        }

        val repairById = repairs.associateBy { it.id }
        repairs.forEach { repair ->
            if (repair.customerId !in customerIds) issues += issue("repair_customer_missing", AuditSeverity.ERROR, "مشتری مرتبط با این تعمیر پیدا نشد.", "تعمیر", repair.id)
            if (repair.garmentName.isBlank()) issues += issue("repair_garment_blank", AuditSeverity.ERROR, "نام لباس تعمیر خالی است.", "تعمیر", repair.id)
            if (repair.priceToman < 0) issues += issue("negative_repair_price", AuditSeverity.ERROR, "مبلغ تعمیر منفی ثبت شده است.", "تعمیر", repair.id)
            if (repair.dueDateJalali.isNotBlank() && JalaliDate.normalize(repair.dueDateJalali) == null) issues += issue("invalid_repair_due_date", AuditSeverity.WARNING, "موعد تعمیر، تاریخ شمسی معتبر نیست.", "تعمیر", repair.id)
        }
        repairPayments.forEach { payment ->
            if (payment.repairOrderId !in repairById) issues += issue("repair_payment_parent_missing", AuditSeverity.ERROR, "تعمیر مرتبط با این پرداخت پیدا نشد.", "پرداخت تعمیر", payment.id)
            if (payment.amountToman <= 0) issues += issue("invalid_repair_payment_amount", AuditSeverity.ERROR, "مبلغ پرداخت تعمیر باید بیشتر از صفر باشد.", "پرداخت تعمیر", payment.id)
            if (JalaliDate.normalize(payment.paymentDateJalali) == null) issues += issue("invalid_repair_payment_date", AuditSeverity.WARNING, "تاریخ پرداخت تعمیر معتبر نیست.", "پرداخت تعمیر", payment.id)
        }
        repairExpenses.forEach { expense ->
            if (expense.repairOrderId !in repairById) issues += issue("repair_expense_parent_missing", AuditSeverity.ERROR, "تعمیر مرتبط با این هزینه پیدا نشد.", "هزینه تعمیر", expense.id)
            if (expense.title.isBlank()) issues += issue("repair_expense_title_blank", AuditSeverity.ERROR, "عنوان هزینه تعمیر خالی است.", "هزینه تعمیر", expense.id)
            if (expense.amountToman <= 0) issues += issue("invalid_repair_expense_amount", AuditSeverity.ERROR, "مبلغ هزینه تعمیر باید بیشتر از صفر باشد.", "هزینه تعمیر", expense.id)
            if (JalaliDate.normalize(expense.expenseDateJalali) == null) issues += issue("invalid_repair_expense_date", AuditSeverity.WARNING, "تاریخ هزینه تعمیر معتبر نیست.", "هزینه تعمیر", expense.id)
        }
        customerMeasurements.forEach { measurement ->
            if (measurement.customerId !in customerIds) issues += issue("measurement_customer_missing", AuditSeverity.ERROR, "مشتری مرتبط با این اندازه پیدا نشد.", "اندازه مشتری", measurement.id)
            if (measurement.measurementName.isBlank() || measurement.measurementValue.isBlank()) issues += issue("measurement_value_blank", AuditSeverity.WARNING, "نام یا مقدار اندازه خالی است.", "اندازه مشتری", measurement.id)
        }
        val garmentIds = garments.mapTo(mutableSetOf()) { it.id }
        orderMeasurementSnapshots.forEach { snapshot ->
            if (snapshot.orderId !in orderById) issues += issue("measurement_snapshot_order_missing", AuditSeverity.ERROR, "سفارش مرتبط با تصویر اندازه پیدا نشد.", "تصویر اندازه سفارش", snapshot.id)
            if (snapshot.garmentId != null && snapshot.garmentId !in garmentIds) issues += issue("measurement_snapshot_garment_missing", AuditSeverity.WARNING, "لباس مرتبط با تصویر اندازه پیدا نشد.", "تصویر اندازه سفارش", snapshot.id)
        }
        garmentCorrections.forEach { correction ->
            if (correction.garmentId !in garmentIds) issues += issue("correction_garment_missing", AuditSeverity.ERROR, "لباس مرتبط با اصلاحیه پیدا نشد.", "اصلاحیه لباس", correction.id)
        }
        orderHistory.forEach { event ->
            if (event.orderId !in orderById) issues += issue("order_history_parent_missing", AuditSeverity.WARNING, "سفارش مرتبط با سابقه تغییر پیدا نشد.", "تاریخچه سفارش", event.id)
        }
        paymentHistory.forEach { event ->
            if (event.orderId !in orderById) issues += issue("payment_history_parent_missing", AuditSeverity.WARNING, "سفارش مرتبط با سابقه پرداخت پیدا نشد.", "تاریخچه پرداخت", event.id)
        }
        repairPaymentHistory.forEach { event ->
            if (event.repairOrderId !in repairById) issues += issue("repair_payment_history_parent_missing", AuditSeverity.WARNING, "تعمیر مرتبط با سابقه پرداخت پیدا نشد.", "تاریخچه پرداخت تعمیر", event.id)
        }
        stageHistory.forEach { event ->
            if (event.garmentId !in garmentIds) issues += issue("stage_history_garment_missing", AuditSeverity.WARNING, "لباس مرتبط با تاریخچه مراحل پیدا نشد.", "تاریخچه مراحل", event.id)
        }

        return issues.sortedWith(compareBy<DataIntegrityIssue> { it.severity.ordinal }.thenBy { it.recordType }.thenBy { it.recordId })
    }

    private fun normalizePhone(value: String): String = value
        .map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + ch.code - '۰'.code).toChar()
                in '٠'..'٩' -> ('0'.code + ch.code - '٠'.code).toChar()
                else -> ch
            }
        }.joinToString("").filter { it.isDigit() }

    private fun issue(code: String, severity: AuditSeverity, message: String, type: String, id: Long) =
        DataIntegrityIssue(code, severity, message, type, id)
}
