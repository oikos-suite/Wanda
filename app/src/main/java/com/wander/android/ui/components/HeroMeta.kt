package com.wander.android.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp

/**
 * The line under a page's name: [facts], after whoever it is by. Their name, in the page's own
 * colour, opens their page.
 */
@Composable
internal fun HeroMeta(facts: String, modifier: Modifier = Modifier, by: String? = null, onOpenBy: () -> Unit = {}) {
    val link = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    Text(
        text = buildAnnotatedString {
            if (!by.isNullOrBlank()) {
                withLink(LinkAnnotation.Clickable(tag = "by", styles = TextLinkStyles(link)) { onOpenBy() }) {
                    append(by)
                }
                if (facts.isNotEmpty()) append("  ")
            }
            append(facts)
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(top = 6.dp)
    )
}
