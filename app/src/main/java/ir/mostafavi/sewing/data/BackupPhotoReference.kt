package ir.mostafavi.sewing.data

/** Whitelisted database target for a photo restored from a backup archive. */
internal data class BackupPhotoReference(
    val table: String,
    val column: String,
    val id: Long
)

/** Stable archive key for a garment's primary photo. */
internal fun garmentPhotoBackupKey(id: Long): String = "garment_${id}_main"

/** Parse only known photo archive keys; never use archive-provided SQL identifiers directly. */
internal fun parseBackupPhotoReference(key: String): BackupPhotoReference? {
    Regex("([0-9]+)_(before|after)").matchEntire(key)?.let { match ->
        val id = match.groupValues[1].toLongOrNull() ?: return null
        val column = if (match.groupValues[2] == "before") "beforePhotoUri" else "afterPhotoUri"
        return BackupPhotoReference("garment_corrections", column, id)
    }
    Regex("garment_([0-9]+)_main").matchEntire(key)?.let { match ->
        val id = match.groupValues[1].toLongOrNull() ?: return null
        return BackupPhotoReference("garments", "photoUri", id)
    }
    return null
}
