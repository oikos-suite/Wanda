package com.wander.android.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** A bright cover, a title and an artist: what the films scroll under the glass. */
@Composable
internal fun ShotRow(title: String, artist: String, colors: List<Color>) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(colors))
        )
        Column(Modifier.padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(artist, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

internal val SHOT_ROWS = listOf(
    Triple("Plage de nuit", "Lune Rousse", listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88))),
    Triple("Ciel de craie", "Les Arpents", listOf(Color(0xFF4FACFE), Color(0xFF00F2FE))),
    Triple("Le grand bleu", "Inès Malo", listOf(Color(0xFF0F2027), Color(0xFF2C5364))),
    Triple("Orage d’été", "Août Club", listOf(Color(0xFFF7971E), Color(0xFFFFD200))),
    Triple("Minuit passé", "Dorian K.", listOf(Color(0xFF7F00FF), Color(0xFFE100FF))),
    Triple("Herbes hautes", "Fougère", listOf(Color(0xFF11998E), Color(0xFF38EF7D))),
    Triple("Vitres", "Sel", listOf(Color(0xFFEE0979), Color(0xFFFF6A00))),
    Triple("Retour", "Lune Rousse", listOf(Color(0xFF3A1C71), Color(0xFFFFAF7B))),
    Triple("Novembre", "Les Arpents", listOf(Color(0xFFC94B4B), Color(0xFF4B134F))),
    Triple("Marée basse", "Les Arpents", listOf(Color(0xFF00C6FF), Color(0xFF0072FF))),
    Triple("Fougère", "Inès Malo", listOf(Color(0xFF56AB2F), Color(0xFFD4FC79))),
    Triple("Hiver 98", "Dorian K.", listOf(Color(0xFF8E2DE2), Color(0xFFFF6FD8))),
    Triple("Sel", "Août Club", listOf(Color(0xFFF12711), Color(0xFFF5AF19))),
    Triple("Nuit claire", "Lune Rousse", listOf(Color(0xFFFF6B6B), Color(0xFFF7B733))),
    Triple("Mix du soir", "Wanda", listOf(Color(0xFF6D5DF6), Color(0xFFE8577D))),
    Triple("Découvertes", "Wanda", listOf(Color(0xFF00A3A3), Color(0xFFB4F8C8))),
    Triple("Énergie", "Wanda", listOf(Color(0xFFFB923C), Color(0xFFF43F5E))),
    Triple("Mix calme", "Wanda", listOf(Color(0xFFFFB1C3), Color(0xFFC4BFFF))),
    Triple("Plage de nuit", "Lune Rousse", listOf(Color(0xFFFF9A8B), Color(0xFFFF6A88))),
    Triple("Ciel de craie", "Les Arpents", listOf(Color(0xFF4FACFE), Color(0xFF00F2FE))),
    Triple("Orage d’été", "Août Club", listOf(Color(0xFFF7971E), Color(0xFFFFD200))),
    Triple("Minuit passé", "Dorian K.", listOf(Color(0xFF7F00FF), Color(0xFFE100FF))),
    Triple("Vitres", "Sel", listOf(Color(0xFFEE0979), Color(0xFFFF6A00))),
    Triple("Herbes hautes", "Fougère", listOf(Color(0xFF11998E), Color(0xFF38EF7D)))
)
