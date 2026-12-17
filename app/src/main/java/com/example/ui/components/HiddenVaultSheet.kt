package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.AppRepository
import com.example.domain.model.AppCustomization
import com.example.domain.model.InstalledApp
import com.example.domain.model.LauncherSettings
import com.example.ui.util.BiometricVaultHelper

@Composable
fun HiddenVaultModal(
    visible: Boolean,
    hiddenApps: List<InstalledApp>,
    customizations: Map<String, AppCustomization>,
    settings: LauncherSettings,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onUnhideApp: (InstalledApp) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f)
    ) {
        FrostedGlassSurface(
            shape = RoundedCornerShape(0.dp),
            tintAlpha = 0.62f,
            drawFullScreenBlurredBackdrop = true,
            modifier = Modifier
                .fillMaxSize()
                .testTag("hidden_vault_modal")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hidden Apps",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("hidden_vault_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Lock & Close Vault",
                            tint = Color.White
                        )
                    }
                }

                Text(
                    text = "Tap an app to open, or tap Unhide to restore it to Home & App Library.",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                if (hiddenApps.isEmpty()) {
                    FrostedGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        tintAlpha = 0.28f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No hidden apps yet",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Long-press any app on Home or App Library and choose \"Hide & Lock App\".",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(hiddenApps, key = { it.uniqueKey }) { app ->
                            val custom = customizations[app.uniqueKey]
                            val displayLabel = custom?.customLabel?.takeIf { it.isNotBlank() } ?: app.label
                            val bmp = rememberAppIconBitmap(
                                appRepository = appRepository,
                                uniqueKey = app.uniqueKey,
                                packageName = app.packageName,
                                activityName = app.activityName,
                                label = displayLabel,
                                iconPackMode = settings.iconPackMode,
                                useIosIconPack = settings.useIosIconPack,
                                customIconType = custom?.customIconType,
                                customIconValue = custom?.customIconValue
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                SquircleAppTile(
                                    label = displayLabel,
                                    iconBitmap = bmp,
                                    iconSizeDp = settings.iconSizeDp.dp,
                                    cornerRadiusDp = settings.iconCornerRadiusDp.dp,
                                    iconPackMode = settings.iconPackMode,
                                    showLabel = true,
                                    isWorkProfile = app.isWorkProfile,
                                    isClonedProfile = app.isClonedProfile,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onUnhideApp(app) }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                        .clickable { onUnhideApp(app) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("unhide_${app.packageName}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = "Unhide $displayLabel",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Unhide",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultPasscodeDialog(
    visible: Boolean,
    existingPinHash: String?,
    onDismiss: () -> Unit,
    onAuthenticated: (newPinHashToSave: String?) -> Unit
) {
    if (!visible) return

    val isCreating = existingPinHash.isNullOrBlank()
    var pinInput by remember(visible) { mutableStateOf("") }
    var errorMsg by remember(visible) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Lock, contentDescription = null)
        },
        title = {
            Text(
                text = if (isCreating) "Create Vault PIN" else "Enter Vault PIN",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                Text(
                    text = if (isCreating) {
                        "No device biometric or lock screen PIN was detected. Set a 4-digit PIN for your Hidden Apps Vault."
                    } else {
                        "Enter your 4-digit Aero Vault PIN to unlock hidden apps."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 8 && it.all(Char::isDigit)) {
                            pinInput = it
                            errorMsg = null
                        }
                    },
                    label = { Text("PIN (4+ digits)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput.length < 4) {
                        errorMsg = "Enter at least 4 digits"
                        return@Button
                    }
                    val hashed = BiometricVaultHelper.hashPin(pinInput)
                    if (isCreating) {
                        onAuthenticated(hashed)
                    } else if (hashed == existingPinHash) {
                        onAuthenticated(null)
                    } else {
                        errorMsg = "Incorrect PIN"
                    }
                },
                modifier = Modifier.testTag("vault_pin_confirm_btn")
            ) {
                Text(if (isCreating) "Set PIN & Unlock" else "Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
