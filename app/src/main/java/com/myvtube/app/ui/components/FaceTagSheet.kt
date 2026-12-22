package com.myvtube.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.myvtube.app.data.PersonEntity
import com.myvtube.app.ml.DetectedFaceCandidate
import com.myvtube.app.ui.theme.YtBackground
import com.myvtube.app.ui.theme.YtRed
import com.myvtube.app.ui.theme.YtSurface
import com.myvtube.app.ui.theme.YtSurfaceElevated
import com.myvtube.app.ui.theme.YtTextPrimary
import com.myvtube.app.ui.theme.YtTextSecondary
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaceTagSheet(
    isVisible: Boolean,
    taggedPeople: List<PersonEntity>,
    allPeople: List<PersonEntity>,
    isScanning: Boolean,
    detectedFaces: List<DetectedFaceCandidate>,
    scanMessage: String?,
    onDismiss: () -> Unit,
    onScanFaces: () -> Unit,
    onTagNewPerson: (name: String, avatarPath: String?, signature: String) -> Unit,
    onTagExistingPerson: (PersonEntity) -> Unit,
    onUntagPerson: (PersonEntity) -> Unit
) {
    if (!isVisible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var manualName by remember { mutableStateOf("") }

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
                text = "People & Face Recognition",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = YtTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Scan this video on-device to detect faces or tag people manually.",
                fontSize = 13.sp,
                color = YtTextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Currently tagged people
            if (taggedPeople.isNotEmpty()) {
                Text("In this video", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = YtTextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    taggedPeople.forEach { person ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(YtSurfaceElevated)
                                .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PersonAvatar(person = person, sizeDp = 26)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(person.name, color = YtTextPrimary, fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = YtTextSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onUntagPerson(person) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Scan Button
            Button(
                onClick = onScanFaces,
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(containerColor = YtRed, contentColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Detecting faces...", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Default.Face, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Video Faces (On-Device AI)", fontWeight = FontWeight.SemiBold)
                }
            }

            if (scanMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(scanMessage, color = YtTextSecondary, fontSize = 12.sp)
            }

            // Detected faces list
            if (detectedFaces.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Detected Faces", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = YtTextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    items(detectedFaces) { face ->
                        var nameInput by remember(face.avatarPath) {
                            mutableStateOf(face.suggestedPerson?.name.orEmpty())
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(YtSurfaceElevated)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = File(face.avatarPath),
                                contentDescription = "Detected face",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                placeholder = { Text("Name person...", fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = YtRed,
                                    unfocusedBorderColor = Color(0xFF444444),
                                    focusedTextColor = YtTextPrimary,
                                    unfocusedTextColor = YtTextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val suggested = face.suggestedPerson
                                    if (suggested != null && nameInput.trim().equals(suggested.name, ignoreCase = true)) {
                                        onTagExistingPerson(suggested)
                                    } else if (nameInput.isNotBlank()) {
                                        onTagNewPerson(nameInput.trim(), face.avatarPath, face.signature)
                                    }
                                },
                                enabled = nameInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = YtRed),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Text("Tag", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Quick tag existing people or manual add
            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = manualName,
                    onValueChange = { manualName = it },
                    placeholder = { Text("Add person by name...", color = YtTextSecondary) },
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
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (manualName.isNotBlank()) {
                            onTagNewPerson(manualName.trim(), null, "")
                            manualName = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.PersonAdd, "Add person", tint = YtRed)
                }
            }

            val untaggedKnown = allPeople.filter { p -> taggedPeople.none { it.id == p.id } }
            if (untaggedKnown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    untaggedKnown.forEach { person ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(YtSurfaceElevated)
                                .clickable { onTagExistingPerson(person) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PersonAvatar(person = person, sizeDp = 22)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ ${person.name}", color = YtTextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonAvatar(person: PersonEntity, sizeDp: Int = 36) {
    val avatarFile = person.avatarPath?.let { File(it) }?.takeIf { it.exists() }
    if (avatarFile != null) {
        AsyncImage(
            model = avatarFile,
            contentDescription = person.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(avatarColorForDomain(person.name)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = person.name.firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (sizeDp * 0.44f).sp
            )
        }
    }
}
