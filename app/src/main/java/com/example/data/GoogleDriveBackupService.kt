package com.example.data

import android.util.Log
import com.example.model.Recipe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class DriveBackupFileInfo(
    val fileId: String,
    val name: String,
    val modifiedTime: String,
    val sizeBytes: Long
)

data class DriveExportResult(
    val fileInfo: DriveBackupFileInfo,
    val exportedCount: Int
)

data class DriveImportResult(
    val fileInfo: DriveBackupFileInfo,
    val payload: RecipeBackupPayload
)

class GoogleDriveBackupService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun findLatestBackupFile(accessToken: String): Result<DriveBackupFileInfo?> =
        withContext(Dispatchers.IO) {
            try {
                val query = URLEncoder.encode(
                    "name='$BACKUP_FILE_NAME' and trashed=false",
                    "UTF-8"
                )
                val fields = URLEncoder.encode("files(id,name,modifiedTime,size)", "UTF-8")
                val url =
                    "https://www.googleapis.com/drive/v3/files?q=$query&spaces=drive&orderBy=modifiedTime%20desc&pageSize=1&fields=$fields"

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(parseDriveError(response.code, body))
                        )
                    }
                    val filesArray = JSONObject(body).optJSONArray("files")
                    val first = if (filesArray != null && filesArray.length() > 0) {
                        filesArray.optJSONObject(0)
                    } else null

                    val info = first?.let {
                        DriveBackupFileInfo(
                            fileId = it.optString("id"),
                            name = it.optString("name", BACKUP_FILE_NAME),
                            modifiedTime = it.optString("modifiedTime"),
                            sizeBytes = it.optString("size").toLongOrNull() ?: 0L
                        )
                    }
                    Result.success(info)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to query Drive backup files", e)
                Result.failure(e)
            }
        }

    suspend fun exportRecipes(
        accessToken: String,
        recipes: List<Recipe>
    ): Result<DriveExportResult> = withContext(Dispatchers.IO) {
        try {
            val jsonPayload = RecipeBackupSerializer.toJson(recipes)
            val existing = findLatestBackupFile(accessToken).getOrElse {
                return@withContext Result.failure(it)
            }

            val mediaBody = jsonPayload.toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = if (existing != null && existing.fileId.isNotBlank()) {
                Request.Builder()
                    .url(
                        "https://www.googleapis.com/upload/drive/v3/files/${existing.fileId}?uploadType=media&fields=id,name,modifiedTime,size"
                    )
                    .header("Authorization", "Bearer $accessToken")
                    .patch(mediaBody)
                    .build()
            } else {
                val metadataJson = JSONObject().apply {
                    put("name", BACKUP_FILE_NAME)
                    put("mimeType", "application/json")
                    put("description", "RecipeCard database backup")
                }.toString()

                val multipartBody = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(
                        metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                    )
                    .addPart(mediaBody)
                    .build()

                Request.Builder()
                    .url(
                        "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime,size"
                    )
                    .header("Authorization", "Bearer $accessToken")
                    .post(multipartBody)
                    .build()
            }

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(parseDriveError(response.code, body))
                    )
                }
                val obj = JSONObject(body)
                val info = DriveBackupFileInfo(
                    fileId = obj.optString("id"),
                    name = obj.optString("name", BACKUP_FILE_NAME),
                    modifiedTime = obj.optString("modifiedTime"),
                    sizeBytes = obj.optString("size").toLongOrNull() ?: jsonPayload.length.toLong()
                )
                Result.success(DriveExportResult(fileInfo = info, exportedCount = recipes.size))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export recipes to Google Drive", e)
            Result.failure(e)
        }
    }

    suspend fun importRecipes(accessToken: String): Result<DriveImportResult> =
        withContext(Dispatchers.IO) {
            try {
                val existing = findLatestBackupFile(accessToken).getOrElse {
                    return@withContext Result.failure(it)
                } ?: return@withContext Result.failure(
                    IllegalStateException("No '$BACKUP_FILE_NAME' backup was found in your Google Drive.")
                )

                val request = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files/${existing.fileId}?alt=media")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(parseDriveError(response.code, body))
                        )
                    }
                    val payload = RecipeBackupSerializer.fromJson(body)
                    Result.success(DriveImportResult(fileInfo = existing, payload = payload))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to import recipes from Google Drive", e)
                Result.failure(e)
            }
        }

    private fun parseDriveError(statusCode: Int, responseBody: String): String {
        val apiMessage = runCatching {
            JSONObject(responseBody).optJSONObject("error")?.optString("message")
        }.getOrNull()
        return when (statusCode) {
            401 -> "Google Drive authorization expired. Please try again to refresh access."
            403 -> apiMessage?.takeIf { it.isNotBlank() }
                ?: "Google Drive access denied (HTTP 403). Please verify Drive API access."
            404 -> "Backup file not found in Google Drive."
            else -> apiMessage?.takeIf { it.isNotBlank() }
                ?: "Google Drive request failed (HTTP $statusCode)."
        }
    }

    companion object {
        private const val TAG = "GoogleDriveBackup"
        const val BACKUP_FILE_NAME = "RecipeCard_Backup.json"
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    }
}
