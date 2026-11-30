package app.claudeui.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.claudeui.android.core.Catalog
import app.claudeui.android.data.AiClient
import app.claudeui.android.data.ChatViewModel
import app.claudeui.android.data.Detection
import app.claudeui.android.data.SavedKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val keyState by vm.keys.collectAsState()
    var input by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var unverified by remember { mutableStateOf<Detection?>(null) }
    var modelsFor by remember { mutableStateOf<String?>(null) }
    var modelList by remember { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()

    // Deteksi otomatis begitu key selesai diketik/ditempel.
    LaunchedEffect(input) {
        error = ""
        unverified = null
        val key = input.trim()
        if (key.length < 20) return@LaunchedEffect
        delay(700)
        busy = true
        val d = try {
            AiClient.detect(key)
        } finally {
            busy = false
        }
        val id = d.providerId
        if (id == null) {
            error = d.message ?: "Penyedia tidak dikenali"
        } else if (d.verified) {
            vm.addKey(SavedKey(id, key, d.model))
            notice = Catalog.get(id).name + " terdeteksi dan aktif"
            input = ""
        } else {
            unverified = d
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(C.paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = C.ink)
            }
            Text("Kunci API", color = C.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Tempel key dari penyedia AI mana pun. Aplikasi mengenali penyedianya otomatis, memeriksa key ke server, lalu memakainya untuk chat.",
                color = C.secondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )

            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(C.white)
                    .border(1.dp, C.line, shape)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it.filter { ch -> !ch.isWhitespace() } },
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                    textStyle = TextStyle(color = C.ink, fontSize = 14.sp),
                    cursorBrush = SolidColor(C.ink),
                    singleLine = true,
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    decorationBox = { inner ->
                        Box {
                            if (input.isEmpty()) Text("Tempel key API di sini", color = C.muted, fontSize = 14.sp)
                            inner()
                        }
                    },
                )
                TextButton(onClick = { show = !show }) {
                    Text(if (show) "Sembunyikan" else "Tampilkan", color = C.terracotta, fontSize = 12.sp)
                }
            }

            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = C.terracotta, strokeWidth = 2.dp)
                    Text("Mendeteksi penyedia…", color = C.secondary, fontSize = 13.sp)
                }
            }
            if (error.isNotEmpty()) Text(error, color = C.danger, fontSize = 13.sp)
            if (notice.isNotEmpty()) Text(notice, color = C.terracotta, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

            val u = unverified
            if (u != null && u.providerId != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(C.white, RoundedCornerShape(14.dp))
                        .border(1.dp, C.line, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Kemungkinan ${Catalog.get(u.providerId).name}", color = C.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text((u.message ?: "Belum bisa diverifikasi.") + " Simpan tetap?", color = C.secondary, fontSize = 12.sp)
                    TextButton(onClick = {
                        vm.addKey(SavedKey(u.providerId, input.trim(), u.model))
                        notice = "Key disimpan tanpa verifikasi"
                        input = ""
                    }) { Text("Simpan tanpa verifikasi", color = C.terracotta) }
                }
            }

            Text("KEY TERSIMPAN", color = C.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            if (keyState.keys.isEmpty()) {
                Text("Belum ada key. Chat aktif setelah key pertama ditambahkan.", color = C.secondary, fontSize = 12.sp)
            }
            keyState.keys.values.toList().forEach { entry ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(C.white, RoundedCornerShape(14.dp))
                        .border(1.dp, C.line, RoundedCornerShape(14.dp))
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = keyState.active == entry.providerId,
                            onClick = { vm.setActiveProvider(entry.providerId) },
                            colors = RadioButtonDefaults.colors(selectedColor = C.terracotta),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(Catalog.get(entry.providerId).name, color = C.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("••••" + entry.key.takeLast(4) + " · " + entry.model, color = C.secondary, fontSize = 12.sp)
                        }
                        IconButton(onClick = { vm.removeKey(entry.providerId) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = C.secondary, modifier = Modifier.size(19.dp))
                        }
                    }
                    TextButton(onClick = {
                        if (modelsFor == entry.providerId) {
                            modelsFor = null
                        } else {
                            scope.launch {
                                val r = AiClient.verifyKey(entry.providerId, entry.key)
                                if (r.ok && r.models.isNotEmpty()) {
                                    modelList = r.models
                                    modelsFor = entry.providerId
                                } else {
                                    error = r.message ?: "Tidak bisa memuat daftar model"
                                }
                            }
                        }
                    }) { Text("Ganti model", color = C.terracotta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }

                    if (modelsFor == entry.providerId) {
                        Column(
                            Modifier
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                        ) {
                            modelList.take(80).forEach { m ->
                                Text(
                                    m,
                                    color = if (m == entry.model) C.terracotta else C.secondary,
                                    fontWeight = if (m == entry.model) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            vm.setModel(entry.providerId, m)
                                            modelsFor = null
                                        }
                                        .padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
            Text(
                "Key disimpan terenkripsi di perangkat dan hanya dikirim ke penyedia yang bersangkutan.",
                color = C.secondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            Spacer(Modifier.size(1.dp))
        }
    }
}
