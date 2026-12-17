package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.data.repository.IosLookAlikeIconRenderer
import com.example.domain.model.AppCustomization
import com.example.domain.model.CustomIconType
import com.example.domain.model.IconPackMode
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeAppSheet(
    app: InstalledApp?,
    existingCustomization: AppCustomization?,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onSave: (uniqueKey: String, customLabel: String?, iconType: CustomIconType?, iconValue: String?, defaultLabel: String) -> Unit
) {
    if (app == null) return

    val scope = rememberCoroutineScope()
    var labelDraft by remember(app.uniqueKey, existingCustomization) {
        mutableStateOf(existingCustomization?.customLabel ?: app.label)
    }
    var iconTypeDraft by remember(app.uniqueKey, existingCustomization) {
        mutableStateOf(existingCustomization?.customIconType)
    }
    var iconValueDraft by remember(app.uniqueKey, existingCustomization) {
        mutableStateOf(existingCustomization?.customIconValue)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = appRepository.saveCustomPhotoIcon(app.uniqueKey, uri)
                if (savedPath != null) {
                    iconTypeDraft = CustomIconType.PHOTO
                    iconValueDraft = savedPath
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Customize App",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Live Icon Preview + Label Text Field
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val previewBmp = rememberAppIconBitmap(
                    appRepository = appRepository,
                    uniqueKey = app.uniqueKey,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    label = labelDraft.ifBlank { app.label },
                    iconPackMode = settings.iconPackMode,
                    useIosIconPack = settings.useIosIconPack,
                    customIconType = iconTypeDraft,
                    customIconValue = iconValueDraft
                )
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(SquircleShape(settings.iconCornerRadiusDp.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBmp != null) {
                        Image(
                            bitmap = previewBmp,
                            contentDescription = labelDraft,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it },
                    label = { Text("App Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customize_app_name_input")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Choose Custom Photo Button
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("customize_app_photo_btn")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose Custom Photo Icon")
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Or Pick a Liquid Glass Preset Icon",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(IosLookAlikeIconRenderer.CoreIconKind.entries, key = { it.name }) { preset ->
                    val selected = iconTypeDraft == CustomIconType.PRESET && iconValueDraft == preset.name
                    val presetBitmap = remember(preset, settings.iconPackMode) {
                        IosLookAlikeIconRenderer.renderPresetIcon(
                            kind = preset,
                            size = 128,
                            translucentAlpha = if (settings.iconPackMode == IconPackMode.LIQUID_GLASS) 195 else 255,
                            clearMode = settings.iconPackMode == IconPackMode.LIQUID_CLEAR
                        ).asImageBitmap()
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                iconTypeDraft = CustomIconType.PRESET
                                iconValueDraft = preset.name
                            }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(SquircleShape(14.dp))
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.5.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = SquircleShape(14.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Image(
                                bitmap = presetBitmap,
                                contentDescription = preset.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = preset.displayName,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        onSave(app.uniqueKey, null, null, null, app.label)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("customize_app_reset_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }

                Button(
                    onClick = {
                        onSave(
                            app.uniqueKey,
                            labelDraft.trim().ifEmpty { app.label },
                            iconTypeDraft,
                            iconValueDraft,
                            app.label
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("customize_app_save_btn")
                ) {
                    Text("Save")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
