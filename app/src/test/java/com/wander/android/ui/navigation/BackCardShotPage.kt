package com.wander.android.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.wander.android.ui.components.SharedArtworkLayout
import com.wander.android.ui.screens.social.ProfileHero
import com.wander.android.ui.screens.social.allFriendsSection
import com.wander.android.ui.screens.social.shotProfile
import com.wander.android.ui.theme.WanderTheme

/**
 * Two pages in the app's own navigation, with its real page transitions ([detailDestination]):
 * Friends' list of everyone, and a friend's profile hero. The face travels between the row and the
 * hero ([com.wander.android.ui.components.sharedArtwork]), and a back swipe takes the profile away
 * as a card ([backCard]).
 */
@Composable
internal fun BackCardShotPage() {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            val nav = rememberNavController()
            val motion = MaterialTheme.motionScheme
            SharedArtworkLayout(Modifier.fillMaxSize()) {
                NavHost(navController = nav, startDestination = FRIENDS) {
                    detailDestination(motion, FRIENDS) {
                        LazyColumn(contentPadding = PaddingValues(top = 48.dp)) {
                            allFriendsSection(
                                friends = ShotFriends,
                                playing = { null },
                                isListeningAlong = { false },
                                onOpenProfile = { name -> nav.navigate("$PROFILE/${indexOf(name)}") },
                                onJoin = {}
                            )
                        }
                    }
                    detailDestination(motion, "$PROFILE/{index}") { entry ->
                        val index = entry.arguments?.getString("index")?.toIntOrNull() ?: 0
                        Column(Modifier.fillMaxSize().padding(top = 48.dp)) {
                            ProfileHero(ShotFriends[index], glowRise = 0.dp)
                        }
                    }
                }
            }
        }
    }
}

internal val ShotFriends = listOf("Camille", "Inès", "Léo", "Manon", "Yanis")
    .mapIndexed { i, name -> shotProfile(name, i + 1) }

private fun indexOf(username: String) = ShotFriends.indexOfFirst { it.username == username }

private const val FRIENDS = "friends"
private const val PROFILE = "profile"
