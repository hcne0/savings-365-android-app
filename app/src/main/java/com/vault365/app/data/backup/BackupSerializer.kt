package com.vault365.app.data.backup

import com.vault365.app.data.local.CompletedTileEntity
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupTileDto(
    val dayIndex: Int,
    val completedAtMillis: Long
)

@Serializable
data class VaultBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val app: String = "Vault 365",
    val challengeYear: Int = SavingsMath.CHALLENGE_YEAR,
    val exportedAtMillis: Long,
    val savingsMode: String,
    val themeMode: String,
    val completedTiles: List<BackupTileDto>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class DecodedBackup(
    val savingsMode: SavingsMode,
    val themeMode: ThemeMode,
    val tiles: List<CompletedTileEntity>
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        savingsMode: SavingsMode,
        themeMode: ThemeMode,
        tiles: List<CompletedTileEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val payload = VaultBackupPayload(
            schemaVersion = VaultBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = exportedAtMillis,
            savingsMode = savingsMode.name,
            themeMode = themeMode.name,
            completedTiles = tiles
                .sortedBy { it.dayIndex }
                .map { BackupTileDto(dayIndex = it.dayIndex, completedAtMillis = it.completedAtMillis) }
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<DecodedBackup> {
        return runCatching {
            val payload = json.decodeFromString<VaultBackupPayload>(rawJson)
            require(payload.schemaVersion >= 1) { "Unsupported backup schema version." }

            val deduplicated = LinkedHashMap<Int, CompletedTileEntity>()
            for (dto in payload.completedTiles) {
                require(dto.dayIndex in 1..SavingsMath.TOTAL_DAYS) {
                    "Backup contains invalid dayIndex: ${dto.dayIndex}"
                }
                val safeTimestamp = if (dto.completedAtMillis > 0L) {
                    dto.completedAtMillis
                } else {
                    System.currentTimeMillis()
                }
                val existing = deduplicated[dto.dayIndex]
                if (existing == null || safeTimestamp > existing.completedAtMillis) {
                    deduplicated[dto.dayIndex] = CompletedTileEntity(
                        dayIndex = dto.dayIndex,
                        completedAtMillis = safeTimestamp
                    )
                }
            }

            val parsedSavingsMode = SavingsMode.entries.firstOrNull { it.name == payload.savingsMode }
                ?: SavingsMode.ROUNDED_TENS
            val parsedThemeMode = ThemeMode.entries.firstOrNull { it.name == payload.themeMode }
                ?: ThemeMode.DARK_SAGE

            DecodedBackup(
                savingsMode = parsedSavingsMode,
                themeMode = parsedThemeMode,
                tiles = deduplicated.values.sortedBy { it.dayIndex }
            )
        }
    }
}
