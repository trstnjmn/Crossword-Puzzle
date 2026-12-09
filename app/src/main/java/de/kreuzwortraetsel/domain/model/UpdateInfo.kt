package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/** Informationen über eine neue App-Version aus `update.json` im Repository. */
@Serializable
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changes: String = "",
)
