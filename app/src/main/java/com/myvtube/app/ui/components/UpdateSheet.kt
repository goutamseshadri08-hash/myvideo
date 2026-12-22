package com.myvtube.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary
import com.myvtube.app.update.AppUpdateHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit
) {
    if (!isVisible) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersionLabel = remember(context) {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = PackageInfoCompat.getLongVersionCode(info)
            "Installed: v${info.versionName} (build $code)"
        } catch (_: Exception) {
            "Installed: v1.0"
        }
    }
    var url by remember { mutableStateOf(AppUpdateHelper.getSavedUpdateUrl(context)) }
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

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
                text = "App Self-Update",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = YtTextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = currentVersionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = YtRed
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Paste an APK URL (e.g., from your PC on Wi-Fi or GitHub Releases) to download and install updates right from MyVTube.",
                fontSize = 13.sp,
                color = YtTextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = url,
                onValueChange = { url = it; statusMessage = null },
                label = { Text("APK Download URL") },
                placeholder = { Text("http://192.168.1.10:8080/app-debug.apk", color = YtTextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = YtRed,
                    unfocusedBorderColor = YtSurfaceElevated,
                    focusedTextColor = YtTextPrimary,
                    unfocusedTextColor = YtTextPrimary,
                    focusedContainerColor = YtBackground,
                    unfocusedContainerColor = YtBackground
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (isDownloading) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    color = YtRed,
                    trackColor = YtSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Downloading... $progress%", color = YtTextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage!!,
                    color = Color(0xFFFF8A80),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    scope.launch {
                        isDownloading = true
                        progress = 0
                        statusMessage = null
                        val result = AppUpdateHelper.downloadAndInstallApk(context, url) { pct ->
                            progress = pct
                        }
                        isDownloading = false
                        result.onFailure { err ->
                            statusMessage = err.localizedMessage ?: "Update failed"
                        }
                    }
                },
                enabled = !isDownloading && url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = YtRed, contentColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(Icons.Default.SystemUpdate, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download & Install Update", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
