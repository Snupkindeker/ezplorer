package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.snupkindeker.ezplorer.data.FileItem
import java.io.File

@Composable
fun FilePreview(
    file: FileItem,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    selected: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    val visual = FileIconMapper.visualFor(file)
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (FileIconMapper.isImage(file)) {
            AsyncImage(
                model = File(file.path),
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = visual.icon,
                contentDescription = file.fileTypeLabel,
                tint = visual.tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}