package ir.mostafavi.sewing.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupPhotoReferenceTest {
    @Test fun parsesExistingCorrectionPhotoKeys() {
        assertEquals(BackupPhotoReference("garment_corrections", "beforePhotoUri", 42L), parseBackupPhotoReference("42_before"))
        assertEquals(BackupPhotoReference("garment_corrections", "afterPhotoUri", 43L), parseBackupPhotoReference("43_after"))
    }

    @Test fun parsesGarmentPhotoKeys() {
        assertEquals("garment_81_main", garmentPhotoBackupKey(81L))
        assertEquals(BackupPhotoReference("garments", "photoUri", 81L), parseBackupPhotoReference(garmentPhotoBackupKey(81L)))
    }

    @Test fun rejectsUnknownOrUnsafePhotoKeys() {
        assertNull(parseBackupPhotoReference("../42_before"))
        assertNull(parseBackupPhotoReference("42_photo"))
        assertNull(parseBackupPhotoReference("garment_abc_main"))
        assertNull(parseBackupPhotoReference("garment_1_main.sql"))
    }
}
