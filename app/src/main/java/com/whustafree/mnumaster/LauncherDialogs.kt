package com.whustafree.mnumaster

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uniffi.mnumaster_core.AppInfo
import uniffi.mnumaster_core.FolderView
import uniffi.mnumaster_core.GlassThemeView
import uniffi.mnumaster_core.Launcher
import uniffi.mnumaster_core.ProposalView

@Composable
internal fun FolderSheet(
    folder: FolderView,
    theme: GlassThemeView?,
    labels: Map<String, String>,
    onAppClick: (String) -> Unit,
    onAppLongClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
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
                Text(folder.name, color = GlassPalette.text(theme), fontSize = 24.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${folder.packages.size} apps · mantén pulsada una app para moverla u ocultarla",
                    color = GlassPalette.text(theme).copy(alpha = 0.75f),
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(16.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4)) {
                    items(folder.packages, key = { it }) { pkg ->
                        AppTile(
                            packageName = pkg,
                            label = labels[pkg] ?: pkg,
                            color = GlassPalette.text(theme),
                            onClick = { onAppClick(pkg) },
                            onLongClick = { onAppLongClick(pkg) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DrawerSheet(
    launcher: Launcher,
    folders: List<FolderView>,
    allFolders: List<FolderView>,
    theme: GlassThemeView?,
    version: Int,
    proposal: ProposalView?,
    labels: Map<String, String>,
    onDismiss: () -> Unit,
    onAsk: (String) -> Unit,
    onAccept: (ProposalView) -> Unit,
    onReject: (ProposalView) -> Unit,
    onAppLongClick: (String) -> Unit,
    onMenu: () -> Unit,
    listMode: Boolean,
    sideMode: Boolean,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var allApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var results by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var contacts by remember { mutableStateOf<List<ContactItem>>(emptyList()) }
    var showAll by remember { mutableStateOf(false) }
    var showMoreContacts by remember { mutableStateOf(false) }
    var sideKey by remember { mutableStateOf<String?>(null) }
    val requestPermissions = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { contacts = ContactsRepository.load(context, 20) }

    // Carga y búsqueda siempre en IO, nunca en composición (evita bloquear el hilo principal).
    LaunchedEffect(version) {
        allApps = withContext(Dispatchers.IO) {
            val apps = launcher.visibleApps()
            AppIcons.ensure(context, context.packageManager, apps.map { it.packageName })
            apps
        }
    }
    LaunchedEffect(query, allApps) {
        results = if (query.isBlank()) allApps else withContext(Dispatchers.IO) { launcher.searchApps(query, 300u) }
    }
    LaunchedEffect(Unit) {
        contacts = withContext(Dispatchers.IO) { ContactsRepository.load(context, 20) }
    }

    val text = GlassPalette.text(theme)
    val launch: (String) -> Unit = { pkg ->
        context.packageManager.getLaunchIntentForPackage(pkg)?.let { context.startActivity(it) }
    }

    GlassBox(
        theme = theme,
        radius = 0.dp,
        tintOverride = GlassPalette.tint(theme).copy(alpha = 0.99f),
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (dragAmount > 22f) {
                        change.consume()
                        onDismiss()
                    }
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(GlassPalette.sheetTint(theme))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.search_hint), color = text.copy(alpha = 0.65f)) },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    text = "⋮",
                    color = text,
                    fontSize = 26.sp,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassPalette.sheetTint(theme))
                        .clickable(onClick = onMenu)
                        .padding(top = 2.dp),
                    textAlign = TextAlign.Center,
                )
            }

            if (proposal != null) {
                ProposalBanner(
                    proposal = proposal,
                    labels = labels,
                    theme = theme,
                    onAccept = { onAccept(proposal) },
                    onReject = { onReject(proposal) },
                )
            }

            if (query.isNotBlank() || sideMode) {
                // Búsqueda o modo lateral (riel de categorías a la derecha, como Smart Launcher)
                Row(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.weight(1f)) {
                        val visibleApps = if (sideKey == null || query.isNotBlank()) {
                            results
                        } else {
                            val pkgs = folders.firstOrNull { it.key == sideKey }?.packages?.toSet().orEmpty()
                            results.filter { it.packageName in pkgs }
                        }
                        if (sideMode && sideKey == null && query.isBlank() && contacts.isNotEmpty()) {
                            SectionHeader(stringResource(R.string.contacts_section), null, text, null)
                            Column {
                                contacts.take(2).forEach { contact ->
                                    ContactRow(
                                        contact = contact,
                                        color = text,
                                        onOpen = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, "content://com.android.contacts/contacts/${contact.id}".toUri())
                                                )
                                            }
                                        },
                                        onCall = {
                                            if (ContactsRepository.canCall(context)) {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_CALL, "tel:${contact.phone}".toUri())) }
                                            } else {
                                                requestPermissions.launch(arrayOf(Manifest.permission.CALL_PHONE))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (sideMode && sideKey != null) {
                            val name = folders.firstOrNull { it.key == sideKey }?.name.orEmpty()
                            SectionHeader(name.uppercase(), "${visibleApps.size}", text, null)
                        } else if (query.isBlank()) {
                            SectionHeader(stringResource(R.string.all_apps_section), "${visibleApps.size}", text, null)
                        }
                        if (listMode) {
                            LazyColumn(Modifier.weight(1f)) {
                                items(visibleApps, key = { it.packageName }) { app ->
                                    AppListRow(app, text, launch, onAppLongClick)
                                }
                            }
                        } else {
                            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f)) {
                                items(visibleApps, key = { it.packageName }) { app ->
                                    AppTile(app.packageName, labels[app.packageName] ?: app.label, text,
                                        { launch(app.packageName) }, { onAppLongClick(app.packageName) })
                                }
                            }
                        }
                    }
                    if (sideMode && query.isBlank()) {
                        Spacer(Modifier.size(10.dp))
                        SideCategoryRail(
                            categories = allFolders,
                            selectedKey = sideKey,
                            color = text,
                            onSelect = { sideKey = it },
                        )
                    }
                }
            } else {
                // Cajón clásico: secciones apiladas con encabezado y divisor
                LazyColumn(Modifier.weight(1f)) {
                    if (contacts.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = stringResource(R.string.contacts_section),
                                action = stringResource(if (showMoreContacts) R.string.show_less else R.string.show_more),
                                color = text,
                                onAction = { showMoreContacts = !showMoreContacts },
                            )
                        }
                        items(if (showMoreContacts) contacts else contacts.take(2), key = { it.id }) { contact ->
                            ContactRow(
                                contact = contact,
                                color = text,
                                onOpen = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, "content://com.android.contacts/contacts/${contact.id}".toUri())
                                        )
                                    }
                                },
                                onCall = {
                                    if (ContactsRepository.canCall(context)) {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_CALL, "tel:${contact.phone}".toUri())) }
                                    } else {
                                        requestPermissions.launch(arrayOf(Manifest.permission.CALL_PHONE))
                                    }
                                },
                            )
                        }
                    } else {
                        item {
                            TextButton(onClick = {
                                requestPermissions.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE))
                            }) {
                                Text(stringResource(R.string.enable_contacts), color = text)
                            }
                        }
                    }
                    item {
                        SectionHeader(
                            title = stringResource(R.string.all_apps_section),
                            action = if (showAll) stringResource(R.string.show_less) else stringResource(R.string.show_more),
                            color = text,
                            onAction = { showAll = !showAll },
                        )
                    }
                    val shown = if (showAll) results else results.take(16)
                    item {
                        AppGridSection(
                            apps = shown,
                            labels = labels,
                            color = text,
                            listMode = listMode,
                            onLaunch = launch,
                            onLongClick = onAppLongClick,
                        )
                    }
                    for (folder in folders) {
                        val pkgs = folder.packages.mapNotNull { pkg -> results.firstOrNull { it.packageName == pkg } }
                        if (pkgs.isEmpty()) continue
                        item { SectionHeader(folder.name.uppercase(), "${pkgs.size}", text, null) }
                        item {
                            AppGridSection(
                                apps = pkgs,
                                labels = labels,
                                color = text,
                                listMode = listMode,
                                onLaunch = launch,
                                onLongClick = onAppLongClick,
                            )
                        }
                    }
                    item {
                        Text(
                            stringResource(R.string.ai_hint),
                            color = text.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Riel vertical de categorías a la derecha del cajón, inspirado en ScrollLetterIndex de Smart Launcher. */
@Composable
private fun SideCategoryRail(
    categories: List<FolderView>,
    selectedKey: String?,
    color: Color,
    onSelect: (String?) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxHeight()
            .width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            RailChip("Todas", selectedKey == null, color) { onSelect(null) }
        }
        items(categories, key = { it.key }) { folder ->
            RailChip(folder.name.take(2).uppercase(), selectedKey == folder.key, color) { onSelect(folder.key) }
        }
    }
}

@Composable
private fun RailChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) Color.Black else color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color.White else Color(0x33000000))
            .border(1.dp, GlassPalette.border(null), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(top = 14.dp),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ContactRow(
    contact: ContactItem,
    color: Color,
    onOpen: () -> Unit,
    onCall: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(contact.name, color = color, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(contact.phone, color = color.copy(alpha = 0.7f), fontSize = 12.sp)
        }
        TextButton(onClick = onCall) { Text("📞", color = color) }
    }
}

@Composable
private fun SectionHeader(title: String, action: String?, color: Color, onAction: (() -> Unit)?) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 8.dp),
    ) {
        Text(title, color = color.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        if (action != null && onAction != null) {
            Text(
                action,
                color = color.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onAction),
            )
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(color.copy(alpha = 0.18f)))
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun AppGridSection(
    apps: List<AppInfo>,
    labels: Map<String, String>,
    color: Color,
    listMode: Boolean,
    onLaunch: (String) -> Unit,
    onLongClick: (String) -> Unit,
) {
    if (listMode) {
        Column {
            apps.forEach { app -> AppListRow(app, color, onLaunch, onLongClick) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            apps.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { app ->
                        Box(Modifier.weight(1f)) {
                            AppTile(
                                packageName = app.packageName,
                                label = labels[app.packageName] ?: app.label,
                                color = color,
                                onClick = { onLaunch(app.packageName) },
                                onLongClick = { onLongClick(app.packageName) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppListRow(
    app: AppInfo,
    color: Color,
    onLaunch: (String) -> Unit,
    onLongClick: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { onLaunch(app.packageName) }, onLongClick = { onLongClick(app.packageName) })
            .padding(vertical = 8.dp),
    ) {
        AppIcon(app.packageName, Modifier.size(42.dp))
        Spacer(Modifier.size(14.dp))
        Text(app.label, color = color, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProposalBanner(
    proposal: ProposalView,
    labels: Map<String, String>,
    theme: GlassThemeView?,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(GlassPalette.tint(theme))
            .border(1.dp, GlassPalette.border(theme), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Text(stringResource(R.string.ai_title), color = GlassPalette.text(theme), fontSize = 15.sp)
        Text(proposal.explanation, color = GlassPalette.text(theme), fontSize = 13.sp)
        Row {
            TextButton(onClick = onAccept) { Text(stringResource(R.string.accept), color = GlassPalette.text(theme)) }
            TextButton(onClick = onReject) { Text(stringResource(R.string.reject), color = GlassPalette.text(theme)) }
        }
    }
}

@Composable
internal fun AppTile(
    packageName: String,
    label: String,
    color: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        AppIcon(packageName, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            color = color,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun MoveSheet(
    folders: List<FolderView>,
    theme: GlassThemeView?,
    onPick: (String) -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 28.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 220.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.move_to), color = GlassPalette.text(theme), fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn {
                    items(folders) { folder ->
                        Text(
                            folder.name,
                            color = GlassPalette.text(theme),
                            fontSize = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(folder.key) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
                TextButton(onClick = onHide) {
                    Text(stringResource(R.string.hide_app), color = GlassPalette.text(theme))
                }
            }
        }
    }
}

private val TINT_PRESETS = listOf(0xFF1A1F3B, 0xFF3B1A2F, 0xFF0F3B2E, 0xFF1A2F3B, 0xFFFFFFFF, 0xFF000000)
private val BORDER_PRESETS = listOf(0x66FFFFFF, 0x80FFB3D9, 0x80A8E6FF, 0x80B8FFC4, 0x80FFE4A8, 0x00000000)

@Composable
internal fun ThemesSheet(
    launcher: Launcher,
    theme: GlassThemeView?,
    version: Int,
    onApply: (ULong) -> Unit,
    onSave: (String, UInt, Float, UInt, UInt) -> Unit,
    onDismiss: () -> Unit,
) {
    var themes by remember { mutableStateOf<List<GlassThemeView>>(emptyList()) }
    LaunchedEffect(version) {
        themes = withContext(Dispatchers.IO) { launcher.listThemes() }
    }
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var opacity by remember { mutableFloatStateOf(0.7f) }
    var tint by remember { mutableLongStateOf(TINT_PRESETS[0].toLong()) }
    var border by remember { mutableLongStateOf(BORDER_PRESETS[0].toLong()) }
    var textWhite by remember { mutableStateOf(true) }
    val text = if (textWhite) 0xFFFFFFFFu else 0xFF000000u
    val check = launcher.checkContrast(text, tint.toULong().toUInt(), opacity)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = theme,
            radius = 28.dp,
            tintOverride = GlassPalette.sheetTint(theme),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 180.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.themes_button), color = GlassPalette.text(theme), fontSize = 20.sp)
                Spacer(Modifier.height(10.dp))
                if (!creating) {
                    themes.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApply(item.id) }
                                .padding(vertical = 10.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(item.tintArgb.toInt()).copy(alpha = item.opacity)),
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                item.name + if (item.active) "  ✓" else "",
                                color = GlassPalette.text(theme),
                            )
                        }
                    }
                    TextButton(onClick = { creating = true }) {
                        Text(stringResource(R.string.new_theme), color = GlassPalette.text(theme))
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.theme_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.theme_opacity), color = GlassPalette.text(theme))
                    Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.2f..1f)
                    Text(stringResource(R.string.theme_tint), color = GlassPalette.text(theme))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TINT_PRESETS.forEach { preset ->
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(preset.toInt()))
                                    .clickable { tint = preset.toLong() },
                            )
                        }
                    }
                    Text(stringResource(R.string.theme_border), color = GlassPalette.text(theme))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BORDER_PRESETS.forEach { preset ->
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (preset == 0L) Color(0x22000000) else Color(preset.toInt()))
                                    .border(
                                        2.dp,
                                        if (border == preset.toLong()) Color.White else Color.Transparent,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable { border = preset.toLong() },
                            )
                        }
                    }
                    Text(stringResource(R.string.theme_text), color = GlassPalette.text(theme))
                    Row {
                        TextButton(onClick = { textWhite = true }) { Text(stringResource(R.string.text_white), color = GlassPalette.text(theme)) }
                        TextButton(onClick = { textWhite = false }) { Text(stringResource(R.string.text_black), color = GlassPalette.text(theme)) }
                    }
                    Text(
                        if (check.passes) stringResource(R.string.contrast_ok) else stringResource(R.string.contrast_warning),
                        color = GlassPalette.text(theme),
                        fontSize = 12.sp,
                    )
                    Button(onClick = {
                        if (name.isNotBlank()) {
                            onSave(name, tint.toULong().toUInt(), opacity, border.toULong().toUInt(), if (check.passes) text else check.suggestedTextArgb)
                            creating = false
                            name = ""
                        }
                    }) { Text(stringResource(R.string.save)) }
                }
            }
        }
    }
}

@Composable
internal fun HiddenSheet(
    launcher: Launcher,
    version: Int,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var hidden by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    LaunchedEffect(version) {
        hidden = withContext(Dispatchers.IO) { launcher.hiddenApps() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassBox(
            theme = null,
            radius = 28.dp,
            tintOverride = GlassPalette.sheetTint(null),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(top = 240.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(stringResource(R.string.hidden_apps), color = Color.White, fontSize = 20.sp)
                if (hidden.isEmpty()) Text(stringResource(R.string.empty_hidden), color = Color.White)
                hidden.forEach { app ->
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(app.label, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUnhide(app.packageName) }) {
                            Text(stringResource(R.string.unhide), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
