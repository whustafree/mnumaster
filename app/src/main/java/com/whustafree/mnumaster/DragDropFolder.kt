package com.whustafree.mnumaster

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView

/** Carpeta abierta con efecto cristal y arrastre de apps a otras carpetas. */
@Composable
internal fun DraggableFolderSheet(
    folder: FolderView,
    allFolders: List<FolderView>,
    theme: GlassThemeView?,
    labels: Map<String, String>,
    onLaunch: (String) -> Unit,
    onMove: (String, String) -> Unit,
    onOptions: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val text = GlassPalette.text(theme)
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var hovered by remember { mutableStateOf<String?>(null) }
    val chipBounds = remember { mutableStateMapOf<String, Rect>() }
    val tilePositions = remember { mutableStateMapOf<String, Offset>() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 32.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 120.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(folder.name, color = text, fontSize = 24.sp, modifier = Modifier.weight(1f))
                    Text(
                        "✕",
                        color = text,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x33000000))
                            .clickable(onClick = onDismiss)
                            .padding(top = 6.dp),
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${folder.packages.size} apps · arrastra una app a una carpeta de abajo",
                    color = text.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4)) {
                    items(folder.packages, key = { it }) { pkg ->
                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { tilePositions[pkg] = it.positionInRoot() }
                                .pointerInput(pkg) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { dragging = pkg },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val origin = tilePositions[pkg] ?: Offset.Zero
                                            dragPos = origin + change.position
                                            hovered = chipBounds.entries.firstOrNull { it.value.contains(dragPos) }?.key
                                        },
                                        onDragEnd = {
                                            val target = hovered
                                            if (target != null && target != folder.key && dragging != null) {
                                                onMove(dragging!!, target)
                                            } else if (dragging != null) {
                                                onOptions(dragging!!)
                                            }
                                            dragging = null
                                            hovered = null
                                        },
                                        onDragCancel = { dragging = null; hovered = null },
                                    )
                                },
                        ) {
                            AppTile(
                                packageName = pkg,
                                label = labels[pkg] ?: pkg,
                                color = text,
                                onClick = { onLaunch(pkg) },
                                onLongClick = {},
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.drop_here), color = text.copy(alpha = 0.8f), fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    allFolders.forEach { target ->
                        Text(
                            target.name,
                            color = if (hovered == target.key) Color.Black else text,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .onGloballyPositioned { chipBounds[target.key] = it.boundsInRoot() }
                                .background(
                                    if (hovered == target.key) Color.White else Color(0x33000000),
                                    RoundedCornerShape(14.dp),
                                )
                                .border(1.dp, GlassPalette.border(theme), RoundedCornerShape(14.dp))
                                .clickable { dragging?.let { onMove(it, target.key) } }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        val pkg = dragging
        if (pkg != null) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(dragPos.x.toInt() - 56, dragPos.y.toInt() - 56) }
                    .size(112.dp)
                    .background(Color(0xAA000000), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(pkg, Modifier.size(64.dp))
            }
        }
    }
}
