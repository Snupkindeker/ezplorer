package com.snupkindeker.ezplorer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

@Composable
fun categoryFilterLabel(filter: String): String = when (filter) {
    CategoryFilters.ALL_FILTER -> stringResource(R.string.filter_all)
    CategoryFilters.OTHER_FILTER -> stringResource(R.string.filter_other)
    else -> filter
}