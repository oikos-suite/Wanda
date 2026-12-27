package com.wander.android.ui.screens.search

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.theme.sectionTitle

/** A heading over one part of the answers; [link] opens all of that part. */
@Composable
internal fun SearchHeading(
    title: String,
    modifier: Modifier = Modifier,
    link: String? = null,
    onLink: () -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = SearchHeadingHeight).padding(start = PageInset, end = 8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.sectionTitle, modifier = Modifier.weight(1f))
        if (link != null) {
            TextButton(onClick = onLink) {
                Text(link, style = MaterialTheme.typography.titleMedium)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp))
            }
        }
    }
}

/** [SearchHeading] as an item of the results, with "All 14" when there are more than the [shown] ones. */
internal fun LazyListScope.searchSectionHeader(
    key: String,
    @StringRes title: Int,
    count: Int = 0,
    shown: Int = count,
    onAll: () -> Unit = {}
) {
    item(key = key, contentType = "section_header") {
        SearchHeading(
            title = stringResource(title),
            link = if (count > shown) stringResource(R.string.search_all_count, count) else null,
            onLink = onAll,
            modifier = Modifier.padding(top = 12.dp).animateItem()
        )
    }
}

/** The room a heading takes, unless large text needs more. */
internal val SearchHeadingHeight = 52.dp
