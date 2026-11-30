package app.claudeui.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.claudeui.android.core.Catalog
import app.claudeui.android.data.ChatViewModel
import app.claudeui.android.data.Conversation
import app.claudeui.android.data.Message
import kotlinx.coroutines.launch

private enum class Screen { Chat, Settings }

@Composable
fun ClaudeApp(vm: ChatViewModel) {
    var screen by remember { mutableStateOf(Screen.Chat) }
    if (screen == Screen.Settings) {
        BackHandler { screen = Screen.Chat }
        SettingsScreen(vm = vm, onBack = { screen = Screen.Chat })
    } else {
        ChatScreen(vm = vm, openSettings = { screen = Screen.Settings })
    }
}

private val suggestions = listOf(
    Triple("Tulis", "Buat atau poles tulisan", "Bantu saya menulis…"),
    Triple("Belajar", "Pahami topik baru", "Jelaskan topik ini kepada saya…"),
    Triple("Buat kode", "Rencanakan atau debug", "Bantu saya membuat kode untuk…"),
    Triple("Curah ide", "Jelajahi kemungkinan", "Mari kita curah ide tentang…"),
)

@Composable
private fun ChatScreen(vm: ChatViewModel, openSettings: () -> Unit) {
    val keys by vm.keys.collectAsState()
    val conversations by vm.conversations.collectAsState()
    val activeId by vm.activeId.collectAsState()
    val busy by vm.busy.collectAsState()
    val streamingId by vm.streamingId.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf("") }
    var modelMenu by remember { mutableStateOf(false) }

    val messages: List<Message> = conversations.firstOrNull { it.id == activeId }?.messages ?: emptyList()
    val activeKey = keys.activeEntry

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = C.panel) {
                DrawerContent(
                    conversations = conversations,
                    activeId = activeId,
                    onNew = { vm.newChat(); scope.launch { drawerState.close() } },
                    onSelect = { vm.select(it); scope.launch { drawerState.close() } },
                    onDelete = { vm.delete(it) },
                    onSettings = { scope.launch { drawerState.close() }; openSettings() },
                )
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(C.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Bilah atas
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = C.ink)
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { modelMenu = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            activeKey?.model ?: "Claude",
                            color = C.ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 200.dp),
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = C.muted)
                    }
                    DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                        keys.keys.values.forEach { k ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        (if (keys.active == k.providerId) "✓ " else "") + Catalog.get(k.providerId).name + " · " + k.model,
                                        fontSize = 14.sp,
                                    )
                                },
                                onClick = { vm.setActiveProvider(k.providerId); modelMenu = false },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Kelola kunci API", fontSize = 14.sp) },
                            onClick = { modelMenu = false; openSettings() },
                        )
                    }
                }
                IconButton(onClick = { vm.newChat() }) {
                    Icon(Icons.Default.Create, contentDescription = "Obrolan baru", tint = C.ink)
                }
            }

            // Isi obrolan
            val scrollState = rememberScrollState()
            val busyNow by rememberUpdatedState(busy)
            LaunchedEffect(Unit) {
                snapshotFlow { scrollState.maxValue }.collect { if (busyNow) scrollState.scrollTo(it) }
            }
            LaunchedEffect(activeId) {
                withFrameNanos { }
                scrollState.scrollTo(scrollState.maxValue)
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (messages.isEmpty()) {
                    Welcome(hasKey = activeKey != null, onPick = { draft = it }, openSettings = openSettings)
                } else {
                    messages.forEach { m ->
                        if (m.role == "user") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Box(
                                    Modifier
                                        .widthIn(max = 300.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(C.faint)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(m.text, color = C.ink, fontSize = 16.sp, lineHeight = 23.sp)
                                }
                            }
                        } else {
                            SelectionContainer {
                                AssistantContent(m.text, streaming = m.id == streamingId)
                            }
                        }
                    }
                    if (busy && streamingId == null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClaudeMark(18.dp)
                            Text("Berpikir…", color = C.secondary, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Composer(
                draft = draft,
                onDraft = { draft = it },
                busy = busy,
                onSend = { vm.send(draft); draft = "" },
                onStop = { vm.stop() },
            )
        }
    }
}

@Composable
private fun Welcome(hasKey: Boolean, onPick: (String) -> Unit, openSettings: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ClaudeMark(38.dp)
        Text(
            "Apa yang bisa saya bantu?",
            color = C.ink,
            fontSize = 26.sp,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
        )
        Text(
            "Tanyakan apa saja, atau pilih salah satu untuk mulai.",
            color = C.secondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        if (!hasKey) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(C.faint)
                    .clickable { openSettings() }
                    .padding(14.dp),
            ) {
                Text("Tambahkan key API dulu", color = C.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    "Tempel key dari penyedia AI mana pun. Penyedianya terdeteksi otomatis.",
                    color = C.secondary,
                    fontSize = 13.sp,
                )
            }
        }
        suggestions.forEach { (title, detail, prefill) ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(C.white)
                    .border(1.dp, C.line, RoundedCornerShape(14.dp))
                    .clickable { onPick(prefill) }
                    .padding(14.dp),
            ) {
                Text(title, color = C.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(detail, color = C.secondary, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun Composer(
    draft: String,
    onDraft: (String) -> Unit,
    busy: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(shape)
            .background(C.white)
            .border(1.dp, C.line, shape)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
    ) {
        BasicTextField(
            value = draft,
            onValueChange = onDraft,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = C.ink, fontSize = 16.sp),
            cursorBrush = SolidColor(C.ink),
            maxLines = 6,
            decorationBox = { inner ->
                Box {
                    if (draft.isEmpty()) Text("Ketik pesan…", color = C.muted, fontSize = 16.sp)
                    inner()
                }
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            val active = busy || draft.isNotBlank()
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (active) C.ink else C.line)
                    .clickable(enabled = active) { if (busy) onStop() else onSend() },
                contentAlignment = Alignment.Center,
            ) {
                if (busy) {
                    Box(Modifier.size(12.dp).background(C.white, RoundedCornerShape(2.dp)))
                } else {
                    Text("↑", color = C.white, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DrawerContent(
    conversations: List<Conversation>,
    activeId: String?,
    onNew: () -> Unit,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSettings: () -> Unit,
) {
    Column(Modifier.fillMaxHeight().padding(12.dp)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ClaudeMark(26.dp)
            Spacer(Modifier.size(8.dp))
            Text("Claude", color = C.ink, fontSize = 22.sp, fontFamily = FontFamily.Serif)
        }
        DrawerRow(onClick = onNew) {
            Icon(Icons.Default.Create, contentDescription = null, tint = C.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(12.dp))
            Text("Obrolan baru", color = C.ink, fontSize = 15.sp)
        }
        Text("Terbaru", color = C.muted, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(conversations, key = { it.id }) { c ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (c.id == activeId) C.faint else C.panel)
                        .clickable { onSelect(c.id) }
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        c.title,
                        color = C.ink,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onDelete(c.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = C.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        DrawerRow(onClick = onSettings) {
            Icon(Icons.Default.Settings, contentDescription = null, tint = C.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(12.dp))
            Text("Setelan · Kunci API", color = C.ink, fontSize = 15.sp)
        }
    }
}

@Composable
private fun DrawerRow(onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
