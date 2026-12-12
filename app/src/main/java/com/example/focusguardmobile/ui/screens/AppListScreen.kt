package com.example.focusguardmobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusguardmobile.model.AppInfo.AppInfo
import com.example.focusguardmobile.ui.components.AppItem
import com.example.focusguardmobile.ui.components.LetterIndexBar
import com.example.focusguardmobile.ui.components.buildLetterIndex
import com.example.focusguardmobile.ui.theme.OutlineDark
import com.example.focusguardmobile.ui.theme.SurfaceDark
import com.example.focusguardmobile.ui.theme.SurfaceRaised
import com.example.focusguardmobile.ui.theme.TextPrimary
import com.example.focusguardmobile.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun AppListScreen(
    apps: List<AppInfo>,
    restrictedPackages: Set<String>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // recalculated only when apps or the query change, not on every recomposition
    val filteredApps = remember(apps, searchQuery) {
        apps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }
    val letterIndex = remember(filteredApps) { buildLetterIndex(filteredApps) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Пошук застосунку", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Очистити", tint = TextSecondary)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = OutlineDark,
                focusedBorderColor = TextSecondary,
                unfocusedContainerColor = SurfaceDark,
                focusedContainerColor = SurfaceDark
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedVisibility(
            visible = filteredApps.isEmpty() && searchQuery.isNotBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Text(
                text = "Нічого не знайдено",
                fontSize = 15.sp,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxSize()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
                    items(
                        items = filteredApps,
                        key = { it.packageName }
                    ) { app ->
                        AppItem(
                            app = app,
                            isRestricted = app.packageName in restrictedPackages,
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                            // while searching, items fade out/in and the rest slide into place
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                // letter index: only when the whole list is shown and it has several letters
                if (searchQuery.isBlank() && letterIndex.size > 1) {
                    LetterIndexBar(
                        letters = letterIndex.map { it.first },
                        activeLetter = activeLetter,
                        onLetterSelected = { i ->
                            activeLetter = letterIndex[i].first
                            scope.launch { listState.scrollToItem(letterIndex[i].second) }
                        },
                        onRelease = { activeLetter = null }
                    )
                }
            }

            // big letter bubble while the finger is on the index
            LetterBubble(letter = activeLetter, modifier = Modifier.align(Alignment.Center))
        }
    }
}

// A separate function: inside the Column above, AnimatedVisibility would resolve to the
// ColumnScope version, which can't be used from the nested Box.
@Composable
private fun LetterBubble(letter: Char?, modifier: Modifier = Modifier) {
    // remember the last letter so it stays visible while the bubble fades out
    // (a plain holder, not State: writing State during composition would trigger extra passes)
    val last = remember { charArrayOf(' ') }
    if (letter != null) last[0] = letter
    val shown = last[0]
    AnimatedVisibility(
        visible = letter != null,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(SurfaceRaised),
            contentAlignment = Alignment.Center
        ) {
            Text(text = shown.toString(), fontSize = 40.sp, color = TextPrimary)
        }
    }
}
