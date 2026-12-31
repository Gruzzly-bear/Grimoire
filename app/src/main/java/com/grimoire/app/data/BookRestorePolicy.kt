package com.grimoire.app.data

/** Keep local document access when applying metadata from a portable backup. */
internal fun mergeBookForRestore(saved: BookEntity, existing: BookEntity?): BookEntity =
    if (existing == null) saved.copy(coverPath = null) else saved.copy(
        id = existing.id,
        coverPath = existing.coverPath,
        sourceUri = existing.sourceUri,
        sourceTreeUri = existing.sourceTreeUri,
        sourceDisplayName = existing.sourceDisplayName,
        sourceAvailable = existing.sourceAvailable,
        filePath = existing.filePath
    )
