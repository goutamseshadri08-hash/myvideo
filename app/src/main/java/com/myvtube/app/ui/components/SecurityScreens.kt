package com.myvtube.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import com.myvtube.app.data.VideoItem
import com.myvtube.app.security.LockManager
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtDivider
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary

@Composable
fun PinLockScreen(
    title: String,
    subtitle: String,
    isSetupMode: Boolean = false,
    allowCancel: Boolean = false,
    onUnlocked: (enteredPin: String) -> Unit,
    onCancel: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val canBiometric = remember(context) { !isSetupMode && LockManager.canUseBiometric(context) }

    var pin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun triggerBiometric() {
        if (activity != null && canBiometric) {
            LockManager.authenticateBiometric(
                activity = activity,
                title = title,
                subtitle = subtitle,
                onSuccess = { onUnlocked("") },
                onError = { /* User can fall back to PIN */ }
            )
        }
    }

    LaunchedEffect(canBiometric) {
        if (canBiometric) {
            triggerBiometric()
        }
    }

    fun handleDigit(digit: String) {
        if (pin.length >= 4) return
        errorText = null
        val updated = pin + digit
        pin = updated
        if (updated.length == 4) {
            if (isSetupMode) {
                if (firstSetupPin == null) {
                    firstSetupPin = updated
                    pin = ""
                } else if (firstSetupPin == updated) {
                    onUnlocked(updated)
                } else {
                    errorText = "PINs didn't match. Try again."
                    firstSetupPin = null
                    pin = ""
                }
            } else {
                if (LockManager.verifyPin(context, updated)) {
                    onUnlocked(updated)
                } else {
                    errorText = "Incorrect PIN"
                    pin = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(YtBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        if (allowCancel) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Icon(Icons.Default.Close, "Cancel", tint = YtTextPrimary)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(YtRed.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, null, tint = YtRed, modifier = Modifier.size(28.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isSetupMode && firstSetupPin != null) "Confirm Your PIN" else title,
                color = YtTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isSetupMode && firstSetupPin != null) "Re-enter your 4-digit PIN" else subtitle,
                color = YtTextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 4 PIN dots
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { index ->
                    val filled = index < pin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) YtRed else Color.Transparent)
                            .border(2.dp, if (filled) YtRed else YtTextSecondary, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorText.orEmpty(),
                color = Color(0xFFFF6B6B),
                fontSize = 12.sp,
                modifier = Modifier.height(18.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(label = digit) { handleDigit(digit) }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    if (canBiometric) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(YtSurfaceElevated)
                                .clickable { triggerBiometric() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Fingerprint, "Biometric", tint = YtRed, modifier = Modifier.size(30.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.size(68.dp))
                    }

                    PinKeyButton(label = "0") { handleDigit("0") }

                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (pin.isNotEmpty()) pin = pin.dropLast(1)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Backspace, "Delete", tint = YtTextPrimary)
                    }
                }
            }

            if (canBiometric) {
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(onClick = { triggerBiometric() }) {
                    Text("Use Fingerprint / Device Lock", color = YtRed, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(YtSurfaceElevated)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = YtTextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsSheet(
    isVisible: Boolean,
    isAppLockEnabled: Boolean,
    hasPin: Boolean,
    hiddenCount: Int,
    onDismiss: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onSetupPin: () -> Unit,
    onOpenVault: () -> Unit
) {
    if (!isVisible) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = YtSurface,
        contentColor = YtTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "App Lock & Private Vault",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = YtTextPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(YtSurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Lock, null, tint = YtRed)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Lock App on Launch", color = YtTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Require PIN or Fingerprint when opening", color = YtTextSecondary, fontSize = 12.sp)
                }
                Switch(
                    checked = isAppLockEnabled,
                    onCheckedChange = onToggleAppLock,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = YtRed)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onOpenVault,
                colors = ButtonDefaults.buttonColors(containerColor = YtRed, contentColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Default.VisibilityOff, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Private Vault ($hiddenCount)", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onSetupPin,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = if (hasPin) "Change 4-Digit PIN" else "Set 4-Digit PIN",
                    color = YtTextSecondary
                )
            }
        }
    }
}

@Composable
fun PrivateVaultDialog(
    isVisible: Boolean,
    hiddenVideos: List<VideoItem>,
    onDismiss: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onUnhideVideo: (VideoItem) -> Unit,
    onDeleteVideo: (VideoItem) -> Unit
) {
    if (!isVisible) return
    val clipboard = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(YtBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(YtSurface)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close Vault", tint = YtTextPrimary)
                }
                Icon(Icons.Default.VisibilityOff, null, tint = YtRed, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Private Vault (${hiddenVideos.size})",
                    color = YtTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(color = YtDivider)

            if (hiddenVideos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No private videos yet.\nUse 'Hide (Private)' on any video or toggle 'Save as Private' when adding a link.",
                        color = YtTextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
                ) {
                    items(hiddenVideos, key = { "vault_${it.id}" }) { video ->
                        YouTubeVideoCard(
                            video = video,
                            onPlay = { onPlayVideo(video) },
                            onToggleFavorite = { onToggleFavorite(video) },
                            onToggleWatchLater = { onToggleWatchLater(video) },
                            onToggleHidden = { onUnhideVideo(video) },
                            onCopyUrl = { clipboard.setText(AnnotatedString(video.streamUrl)) },
                            onDelete = { onDeleteVideo(video) }
                        )
                    }
                }
            }
        }
    }
}
