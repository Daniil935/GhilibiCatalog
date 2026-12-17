package com.practicum.myapplication.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.practicum.myapplication.viewmodel.ProfileViewModel
import java.io.File

@Composable
fun EditProfileScreen(
    viewModelFactory: ViewModelProvider.Factory,
    onDone: () -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel: ProfileViewModel = viewModel(factory = viewModelFactory)
    val draft by viewModel.draft.collectAsState()
    val draftReady by viewModel.draftReady.collectAsState()
    val context = LocalContext.current

    var showPhotoDialog by remember { mutableStateOf(false) }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.updateAvatarUri(uri.toString())
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) viewModel.updateAvatarUri(cameraUri?.toString().orEmpty())
    }

    if (showPhotoDialog) {
        Dialog(onDismissRequest = { showPhotoDialog = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Изменить фотографию", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.size(8.dp))
                    Text("Выбери источник фотографии")
                    Spacer(Modifier.size(16.dp))
                    Button(
                        onClick = {
                            showPhotoDialog = false
                            galleryLauncher.launch(arrayOf("image/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Выбрать из галереи") }
                    Button(
                        onClick = {
                            showPhotoDialog = false
                            val photoFile = File.createTempFile(
                                "profile_photo_", ".jpg", context.cacheDir
                            )
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                photoFile
                            )
                            cameraUri = uri
                            cameraLauncher.launch(uri)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Сделать фото") }
                    TextButton(onClick = { showPhotoDialog = false }) {
                        Text("Отмена")
                    }
                }
            }
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = "Редактирование профиля",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.size(16.dp))

            ProfileAvatar(
                avatarUri = draft.avatarUri,
                modifier = Modifier
                    .size(132.dp)
                    .clickable { showPhotoDialog = true }
            )
            TextButton(onClick = { showPhotoDialog = true }) {
                Text("Изменить фотографию")
            }

            OutlinedTextField(
                value = draft.fullName,
                onValueChange = viewModel::updateFullName,
                label = { Text("ФИО") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.favoriteFilm,
                onValueChange = viewModel::updateFavoriteFilm,
                label = { Text("Любимый фильм Studio Ghibli") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.favoriteDirector,
                onValueChange = viewModel::updateFavoriteDirector,
                label = { Text("Любимый режиссёр") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = draft.portfolioUrl,
                onValueChange = viewModel::updatePortfolioUrl,
                label = { Text("Ссылка на PDF-портфолио") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.size(16.dp))
            Button(
                onClick = { viewModel.saveDraft(onDone) },
                enabled = draftReady,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Готово") }
            TextButton(onClick = onBackClick, modifier = Modifier.fillMaxWidth()) {
                Text("Назад без сохранения")
            }
        }
    }
}
