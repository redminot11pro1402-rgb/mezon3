package ir.mostafavi.sewing.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GarmentWorkflowStagesTest {
    @Test fun exposesAllNineAtelierMilestonesInOrder() {
        assertEquals(
            listOf(
                "اندازه گیری",
                "دریافت پارچه",
                "الگو سازی",
                "برش پارچه",
                "پرو اول",
                "پرو دوم",
                "پرو سوم",
                "آماده تحویل",
                "تحویل شد"
            ),
            GarmentWorkflowStages.ordered
        )
    }

    @Test fun finalStageRecognizesNewAndLegacyLabels() {
        assertTrue(GarmentWorkflowStages.isDelivered(GarmentWorkflowStages.DELIVERED))
        assertTrue(GarmentWorkflowStages.isDelivered("تحویل‌شده"))
        assertTrue(GarmentWorkflowStages.isDelivered("تحویل لباس"))
    }
}
