package com.asisqr.ucv.ui.common

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.asisqr.ucv.data.repository.StudentRepository
import com.asisqr.ucv.ui.theme.DarkBlue

@Composable
fun AvatarImage(
    userId: String?,
    avatarUpdatedAt: String?,
    firstNames: String?,
    lastNames: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(userId, avatarUpdatedAt) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(userId, avatarUpdatedAt) {
        if (!userId.isNullOrBlank()) {
            val repo = StudentRepository(context)
            val bmp = repo.getAvatarBitmap(userId, avatarUpdatedAt)
            bitmap = bmp
        } else {
            bitmap = null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(DarkBlue),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Foto de perfil",
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initials = getInitials(firstNames, lastNames)
            Text(
                text = initials,
                style = if (size > 80.dp) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun getInitials(firstNames: String?, lastNames: String?): String {
    val f = firstNames?.trim()?.take(1)?.uppercase() ?: ""
    val l = lastNames?.trim()?.take(1)?.uppercase() ?: ""
    val res = "$f$l"
    return if (res.isNotBlank()) res else "U"
}
