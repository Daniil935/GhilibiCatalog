package com.practicum.myapplication.data.repository

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.database.Cursor
import com.practicum.myapplication.data.local.preferences.ProfileDataStore
import com.practicum.myapplication.domain.model.UserProfile
import com.practicum.myapplication.domain.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ProfileRepositoryImpl(
    private val dataStore: ProfileDataStore,
    context: Context
) : ProfileRepository {

    private val downloadManager =
        context.applicationContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    override val profile: Flow<UserProfile> = dataStore.profile

    override suspend fun saveProfile(profile: UserProfile) {
        dataStore.saveProfile(profile)
    }

    override suspend fun downloadPortfolio(url: String): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse(url.trim())
        if ((uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank()) {
            throw IllegalArgumentException("Укажи корректную ссылку на PDF-портфолио.")
        }

        validatePdfLink(uri.toString())

        val request = DownloadManager.Request(uri)
            .setTitle("Портфолио")
            .setDescription("Загрузка PDF-портфолио")
            .setMimeType("application/pdf")
            .setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)

        val downloadId = downloadManager.enqueue(request)

        withTimeout(10 * 60 * 1000L) {
            while (true) {
                val query = DownloadManager.Query().setFilterById(downloadId)
                val cursor: Cursor? = downloadManager.query(query)
                val status: Int
                val reason: Int

                if (cursor == null || !cursor.moveToFirst()) {
                    cursor?.close()
                    throw IOException("Не удалось получить состояние загрузки.")
                }

                try {
                    status = cursor.getInt(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                    )
                    reason = cursor.getInt(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                    )
                } finally {
                    cursor.close()
                }

                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        return@withTimeout downloadManager
                            .getUriForDownloadedFile(downloadId)
                            ?.toString()
                            ?: throw IOException("Файл загружен, но его не удалось открыть.")
                    }
                    DownloadManager.STATUS_FAILED -> {
                        throw IOException("Не удалось скачать портфолио. Код ошибки: $reason")
                    }
                }
                delay(500)
            }
            @Suppress("UNREACHABLE_CODE")
            ""
        }
    }
    private fun validatePdfLink(link: String) {
        val connection = (URL(link).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Range", "bytes=0-4")
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }

        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IOException("Ссылка недоступна (HTTP $responseCode). Проверь адрес портфолио.")
            }

            val signature = ByteArray(5)
            var count = 0
            connection.inputStream.use { input ->
                while (count < signature.size) {
                    val read = input.read(signature, count, signature.size - count)
                    if (read == -1) break
                    count += read
                }
            }

            val isPdf = count == 5 &&
                signature[0] == '%'.code.toByte() &&
                signature[1] == 'P'.code.toByte() &&
                signature[2] == 'D'.code.toByte() &&
                signature[3] == 'F'.code.toByte() &&
                signature[4] == '-'.code.toByte()

            if (!isPdf) {
                throw IOException("По этой ссылке не найден PDF-файл. Проверь ссылку на портфолио.")
            }
        } catch (error: IOException) {
            if (error.message?.contains("HTTP ") == true ||
                error.message?.contains("не найден PDF") == true) {
                throw error
            }
            throw IOException("Не удалось проверить ссылку. Проверь подключение к интернету и адрес портфолио.", error)
        } finally {
            connection.disconnect()
        }
    }

}
