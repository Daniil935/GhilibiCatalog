package com.practicum.myapplication.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.practicum.myapplication.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    viewModelFactory: ViewModelProvider.Factory,
    onEditClick: () -> Unit
) {
    val viewModel: ProfileViewModel = viewModel(factory = viewModelFactory)
    val profile by viewModel.profile.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(downloadState.downloadedUri) {
        val downloadedUri = downloadState.downloadedUri ?: return@LaunchedEffect
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(downloadedUri), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.showDownloadError("Портфолио скачано, но на устройстве нет приложения для открытия PDF.")
        } catch (_: SecurityException) {
            viewModel.showDownloadError("Портфолио скачано, но не удалось получить доступ к PDF-файлу.")
        } catch (_: Exception) {
            viewModel.showDownloadError("Портфолио скачано, но не удалось открыть PDF.")
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = "Мой профиль",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.size(24.dp))
            ProfileAvatar(
                avatarUri = profile.avatarUri,
                modifier = Modifier.size(132.dp)
            )
            Spacer(modifier = Modifier.size(16.dp))

            Text(
                text = profile.fullName.ifBlank { "Имя пока не указано" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.size(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Любимый фильм",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = profile.favoriteFilm.ifBlank { "Не указан" },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = "Любимый режиссёр",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = profile.favoriteDirector.ifBlank { "Не указан" },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.size(24.dp))
            Button(onClick = onEditClick, modifier = Modifier.fillMaxWidth()) {
                Text("Редактировать профиль")
            }

            Button(
                onClick = { viewModel.downloadPortfolio() },
                enabled = !downloadState.isDownloading && profile.portfolioUrl.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (downloadState.isDownloading) "Загрузка..." else "Скачать портфолио (PDF)")
            }

            downloadState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (downloadState.downloadedUri != null && downloadState.error == null) {
                Text(
                    text = "Портфолио скачано. Открываем PDF...",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (downloadState.error != null || downloadState.downloadedUri != null) {
                TextButton(onClick = { viewModel.clearDownloadState() }) {
                    Text("Скрыть сообщение")
                }
            }
        }
    }
}

@Composable
internal fun ProfileAvatar(
    avatarUri: String,
    modifier: Modifier = Modifier
) {
    if (avatarUri.isNotBlank()) {
        AsyncImage(
            model = avatarUri,
            contentDescription = "Фотография профиля",
            modifier = modifier.clip(CircleShape)
        )
    } else {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text("👤", style = MaterialTheme.typography.displayMedium)
        }
    }
}
