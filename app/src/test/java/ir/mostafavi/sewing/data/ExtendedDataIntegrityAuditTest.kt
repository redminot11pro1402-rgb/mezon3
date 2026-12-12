package ir.mostafavi.sewing.data

import org.junit.Assert.assertTrue
import org.junit.Test

class ExtendedDataIntegrityAuditTest {
    @Test fun detectsBrokenRepairRelationshipsAndInvalidRepairAmounts() {
        val issues = DataIntegrityAudit.inspect(
            customers = listOf(Customer(id = 1, fullName = "مشتری")),
            orders = emptyList(),
            garments = emptyList(),
            payments = emptyList(),
            repairs = listOf(RepairOrder(id = 10, customerId = 99, garmentName = "", priceToman = -1)),
            repairPayments = listOf(RepairPayment(id = 11, repairOrderId = 404, amountToman = 0, paymentDateJalali = "نامعتبر")),
            repairExpenses = listOf(RepairExpense(id = 12, repairOrderId = 404, title = "", amountToman = -5, expenseDateJalali = "نامعتبر"))
        )
        val codes = issues.map { it.code }.toSet()
        assertTrue("repair customer reference", "repair_customer_missing" in codes)
        assertTrue("repair garment name", "repair_garment_blank" in codes)
        assertTrue("negative repair price", "negative_repair_price" in codes)
        assertTrue("orphan repair payment", "repair_payment_parent_missing" in codes)
        assertTrue("invalid repair payment amount", "invalid_repair_payment_amount" in codes)
        assertTrue("orphan repair expense", "repair_expense_parent_missing" in codes)
        assertTrue("invalid repair expense amount", "invalid_repair_expense_amount" in codes)
    }

    @Test fun detectsOrphanMeasurementsCorrectionsAndHistory() {
        val issues = DataIntegrityAudit.inspect(
            customers = emptyList(),
            orders = emptyList(),
            garments = emptyList(),
            payments = emptyList(),
            customerMeasurements = listOf(CustomerMeasurement(id = 1, customerId = 50, measurementName = "قد", measurementValue = "170")),
            orderMeasurementSnapshots = listOf(OrderMeasurementSnapshot(id = 2, orderId = 60, garmentId = 70, measurementName = "قد", measurementValue = "170")),
            garmentCorrections = listOf(GarmentCorrection(id = 3, garmentId = 70, fittingStage = "پرو اول", title = "اصلاح", description = "", correctionDateJalali = "1405/01/01")),
            orderHistory = listOf(OrderChangeHistory(id = 4, orderId = 60, oldTitle = "", newTitle = "", oldDescription = "", newDescription = "", oldDueDateJalali = "", newDueDateJalali = "", oldWageToman = 0, newWageToman = 0)),
            paymentHistory = listOf(PaymentHistory(id = 5, paymentId = 8, orderId = 60, action = "حذف")),
            repairPaymentHistory = listOf(RepairPaymentHistory(id = 6, repairPaymentId = 9, repairOrderId = 60, action = "حذف")),
            stageHistory = listOf(GarmentStageHistory(id = 7, garmentId = 70, fromStage = "الف", toStage = "ب"))
        )
        val codes = issues.map { it.code }.toSet()
        assertTrue("orphan customer measurement", "measurement_customer_missing" in codes)
        assertTrue("orphan order snapshot", "measurement_snapshot_order_missing" in codes)
        assertTrue("orphan garment snapshot", "measurement_snapshot_garment_missing" in codes)
        assertTrue("orphan correction", "correction_garment_missing" in codes)
        assertTrue("orphan order history", "order_history_parent_missing" in codes)
        assertTrue("orphan payment history", "payment_history_parent_missing" in codes)
        assertTrue("orphan repair payment history", "repair_payment_history_parent_missing" in codes)
        assertTrue("orphan stage history", "stage_history_garment_missing" in codes)
    }
}
