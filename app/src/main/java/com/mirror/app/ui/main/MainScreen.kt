package com.mirror.app.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mirror.app.R
import com.mirror.app.ui.theme.ElevatedSurface
import com.mirror.app.ui.theme.MirrorCanvas
import com.mirror.app.ui.theme.MutedSilver
import com.mirror.app.ui.theme.ThroneGold
import com.mirror.app.ui.theme.WarmIvory

private data class MirrorTab(
    val label: String,
    val icon: ImageVector,
    val title: String,
    val body: String,
)

@Composable
fun MainScreen() {
    var selected by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        MirrorTab(
            label = stringResource(R.string.tab_mirror),
            icon = Icons.Outlined.Face,
            title = stringResource(R.string.mirror),
            body = stringResource(R.string.mirror_instruction),
        ),
        MirrorTab(
            label = stringResource(R.string.tab_throne),
            icon = Icons.Outlined.EmojiEvents,
            title = stringResource(R.string.throne_placeholder_title),
            body = stringResource(R.string.throne_placeholder_body),
        ),
        MirrorTab(
            label = stringResource(R.string.tab_circle),
            icon = Icons.Outlined.Groups,
            title = stringResource(R.string.circle_placeholder_title),
            body = stringResource(R.string.circle_placeholder_body),
        ),
    )

    Scaffold(
        containerColor = MirrorCanvas,
        bottomBar = {
            NavigationBar(
                containerColor = ElevatedSurface,
                tonalElevation = 0.dp,
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MirrorCanvas,
                            selectedTextColor = ThroneGold,
                            indicatorColor = ThroneGold,
                            unselectedIconColor = MutedSilver,
                            unselectedTextColor = MutedSilver,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
        ) {
            val tab = tabs[selected]
            when (selected) {
                0 -> MirrorTabPreview()
                1 -> Placeholder(icon = tab.icon, title = tab.title, body = tab.body)
                2 -> Placeholder(icon = tab.icon, title = tab.title, body = tab.body)
            }
        }
    }
}

@Composable
private fun Placeholder(icon: ImageVector, title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ThroneGold,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = WarmIvory,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MutedSilver,
            textAlign = TextAlign.Center,
        )
    }
}
