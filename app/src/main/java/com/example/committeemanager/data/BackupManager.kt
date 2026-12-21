package com.example.committeemanager.data

import android.content.Context
import org.json.JSONObject
import java.io.File

/** A backup snapshot stored in the app's private files folder. */
data class BackupInfo(
    val file: File,
    val createdAt: Long,
    val committeeCount: Int,
    val memberCount: Int,
    val sizeBytes: Long,
)

/** Creates, lists and restores local backup files of all committee data. */
class BackupManager(context: Context) {

    private val repository = CommitteeRepository(context)
    private val backupDir = File(context.applicationContext.filesDir, "backups")

    fun createBackup(): BackupInfo {
        backupDir.mkdirs()
        val now = System.currentTimeMillis()
        val file = File(backupDir, "backup_$now.json")
        file.writeText(repository.exportBackupJson(now))
        pruneOldBackups()
        return readInfo(file) ?: error("Backup was written but could not be read back")
    }

    fun listBackups(): List<BackupInfo> =
        backupDir.listFiles { file -> file.name.startsWith("backup_") && file.extension == "json" }
            .orEmpty()
            .mapNotNull(::readInfo)
            .sortedByDescending { it.createdAt }

    fun latestBackup(): BackupInfo? = listBackups().firstOrNull()

    /** @throws IllegalArgumentException when the file is not a valid backup. */
    fun restore(backup: BackupInfo): Int = repository.restoreBackupJson(backup.file.readText())

    /** @throws IllegalArgumentException when [json] is not a valid backup. */
    fun restoreFromJson(json: String): Int = repository.restoreBackupJson(json)

    private fun readInfo(file: File): BackupInfo? = runCatching {
        val json = file.readText()
        val committees = repository.parseBackupJson(json)
        BackupInfo(
            file = file,
            createdAt = JSONObject(json).optLong("createdAt", file.lastModified()),
            committeeCount = committees.size,
            memberCount = committees.sumOf { it.members.size },
            sizeBytes = file.length(),
        )
    }.getOrNull()

    private fun pruneOldBackups() {
        listBackups().drop(MAX_BACKUPS).forEach { it.file.delete() }
    }

    companion object {
        private const val MAX_BACKUPS = 10
    }
}
