package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.util.PhotoStorageHelper
import java.io.File

@Composable
fun RecipePhotoView(
    localPhotoPath: String,
    photoThumbnailBase64: String,
    photoUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val localFile = remember(localPhotoPath) {
        if (localPhotoPath.isNotBlank()) File(localPhotoPath).takeIf { it.exists() } else null
    }
    val decodedThumbnail: Bitmap? = remember(photoThumbnailBase64, localFile) {
        if (localFile == null && photoThumbnailBase64.isNotBlank()) {
            PhotoStorageHelper.decodeBase64Bitmap(photoThumbnailBase64)
        } else null
    }

    Box(modifier = modifier) {
        when {
            localFile != null -> {
                AsyncImage(
                    model = localFile,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            decodedThumbnail != null -> {
                Image(
                    bitmap = decodedThumbnail.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            photoUrl.isNotBlank() -> {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = contentDescription,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
