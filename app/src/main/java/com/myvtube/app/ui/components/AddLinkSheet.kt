package com.myvtube.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.myvtube.app.network.ExtractedVideo
import com.myvtube.app.ui.AddLinkUiState
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLinkSheet(
    state: AddLinkUiState,
    onDismiss: () -> Unit,
    onUrlChange: (String) -> Unit,
    onScan: () -> Unit,
    onSave: (ExtractedVideo, String, Boolean, Boolean, Boolean) -> Unit,
    onSaveAll: (List<ExtractedVideo>, Boolean, Boolean) -> Unit
) {
    if (!state.isVisible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var saveAsPrivate by remember { mutableStateOf(false) }
    var saveForOffline by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                text = "Add Video Link",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = YtTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Paste any direct video (.mp4, .m3u8) or webpage link containing videos",
                fontSize = 13.sp,
                color = YtTextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = state.urlInput,
                onValueChange = onUrlChange,
                placeholder = { Text("https://...", color = YtTextSecondary) },
                leadingIcon = { Icon(Icons.Default.Link, null, tint = YtTextSecondary) },
                trailingIcon = {
                    IconButton(onClick = {
                        val text = clipboard.getText()?.text
                        if (!text.isNullOrBlank()) {
                            onUrlChange(text)
                        }
                    }) {
                        Icon(Icons.Default.ContentPaste, "Paste", tint = YtTextPrimary)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onScan() }),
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

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Save in Private / Hidden Vault", color = YtTextSecondary, fontSize = 13.sp)
                Switch(
                    checked = saveAsPrivate,
                    onCheckedChange = { saveAsPrivate = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = YtRed)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Save for Offline Watch", color = YtTextSecondary, fontSize = 13.sp)
                    Text(
                        "Downloads direct video links (.mp4, .webm, .mkv)",
                        color = YtTextSecondary.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = saveForOffline,
                    onCheckedChange = { saveForOffline = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = YtRed)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onScan,
                enabled = !state.isExtracting && state.urlInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = YtRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                if (state.isExtracting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Scanning link for videos...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Find Videos", fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.error,
                    color = Color(0xFFFF6B6B),
                    fontSize = 13.sp
                )
            }

            if (state.candidates.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Found ${state.candidates.size} video${if (state.candidates.size > 1) "s" else ""}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = YtTextSecondary
                    )
                    if (state.candidates.size > 1) {
                        Button(
                            onClick = { onSaveAll(state.candidates, saveAsPrivate, saveForOffline) },
                            colors = ButtonDefaults.buttonColors(containerColor = YtRed, contentColor = Color.White),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add All (${state.candidates.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(state.candidates) { candidate ->
                        CandidateCard(
                            candidate = candidate,
                            onSaveOnly = { title -> onSave(candidate, title, false, saveAsPrivate, saveForOffline) },
                            onSaveAndPlay = { title -> onSave(candidate, title, true, saveAsPrivate, saveForOffline) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateCard(
    candidate: ExtractedVideo,
    onSaveOnly: (String) -> Unit,
    onSaveAndPlay: (String) -> Unit
) {
    var titleInput by remember(candidate.streamUrl) { mutableStateOf(candidate.title) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(YtSurfaceElevated)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (candidate.thumbnailUrl != null) {
                    AsyncImage(
                        model = candidate.thumbnailUrl,
                        contentDescription = candidate.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(Icons.Default.PlayArrow, null, tint = YtTextSecondary)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = candidate.mediaType,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.sourceDomain,
                    color = YtTextSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = candidate.streamUrl,
                    color = YtTextSecondary.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text("Title", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = YtRed,
                unfocusedBorderColor = Color(0xFF444444),
                focusedTextColor = YtTextPrimary,
                unfocusedTextColor = YtTextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onSaveOnly(titleInput) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp), tint = YtTextPrimary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save", color = YtTextPrimary)
            }
            Button(
                onClick = { onSaveAndPlay(titleInput) },
                colors = ButtonDefaults.buttonColors(containerColor = YtRed, contentColor = Color.White),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play Now")
            }
        }
    }
}
