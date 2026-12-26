package com.snupkindeker.ezplorer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.OverviewCategory

@Composable
fun OverviewCategory.displayTitle(): String = when {
    !isBuiltin -> title
    id == "documents" -> stringResource(R.string.category_documents)
    id == "images" -> stringResource(R.string.category_images)
    id == "videos" -> stringResource(R.string.category_videos)
    id == "music" -> stringResource(R.string.category_music)
    id == "archives" -> stringResource(R.string.category_archives)
    id == "apk" -> stringResource(R.string.category_apk)
    else -> title
}