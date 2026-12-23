package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import com.example.data.RecipeBackupSerializer
import java.io.File

object BackupShareHelper {

    const val GOOGLE_DRIVE_PACKAGE = "com.google.android.apps.docs"
    private const val BACKUP_CACHE_DIR = "backups"

    fun isGoogleDriveInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    GOOGLE_DRIVE_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(GOOGLE_DRIVE_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun writeTempBackupFile(context: Context, json: String): File {
        val dir = File(context.cacheDir, BACKUP_CACHE_DIR).apply { mkdirs() }
        val file = File(dir, RecipeBackupSerializer.BACKUP_FILE_NAME)
        file.writeText(json, Charsets.UTF_8)
        return file
    }

    fun buildSaveToDriveIntent(context: Context, file: File): Intent? {
        if (!isGoogleDriveInstalled(context)) return null
        val jsonIntent = createShareIntent(
            context = context,
            file = file,
            mimeType = RecipeBackupSerializer.BACKUP_MIME_TYPE,
            targetPackage = GOOGLE_DRIVE_PACKAGE
        )
        if (jsonIntent.resolveActivity(context.packageManager) != null) {
            return jsonIntent
        }
        // Fallback MIME type for older Google Drive app builds that register wildcard SEND filters.
        val wildcardIntent = createShareIntent(
            context = context,
            file = file,
            mimeType = "*/*",
            targetPackage = GOOGLE_DRIVE_PACKAGE
        )
        return wildcardIntent.takeIf { it.resolveActivity(context.packageManager) != null }
    }

    fun buildShareChooserIntent(context: Context, file: File): Intent {
        val shareIntent = createShareIntent(
            context = context,
            file = file,
            mimeType = RecipeBackupSerializer.BACKUP_MIME_TYPE,
            targetPackage = null
        )
        return Intent.createChooser(shareIntent, "Share RecipeCard Backup").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun createShareIntent(
        context: Context,
        file: File,
        mimeType: String,
        targetPackage: String?
    ): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, RecipeBackupSerializer.BACKUP_FILE_NAME)
            putExtra(Intent.EXTRA_TITLE, RecipeBackupSerializer.BACKUP_FILE_NAME)
            clipData = ClipData.newRawUri("RecipeCard Backup", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetPackage != null) {
                setPackage(targetPackage)
            }
        }
    }
}
