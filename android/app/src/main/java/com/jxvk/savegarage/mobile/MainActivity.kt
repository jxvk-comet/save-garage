package com.jxvk.savegarage.mobile

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date

private val Bg = Color(0xFF090B12)
private val SurfaceDark = Color(0xFF141824)
private val Accent = Color(0xFFB7A2FF)
private val Muted = Color(0xFF9AA3B5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val backupDir = File(filesDir, "backups").apply { mkdirs() }
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Bg, surface = SurfaceDark, primary = Accent,
                    onBackground = Color(0xFFF4F5FA), onSurface = Color(0xFFF4F5FA)
                )
            ) {
                GarageHome(
                    backupDir = backupDir,
                    importFile = { uri -> copyIntoVault(uri, backupDir) },
                    exportFile = { file, uri -> copyOut(file, uri) },
                    deleteFile = { it.delete() }
                )
            }
        }
    }

    private fun copyIntoVault(uri: Uri, dir: File): String {
        val rawName = contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "save-file"
        val safeName = rawName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._ -]"), "_").take(100)
        val destination = File(dir, "${System.currentTimeMillis()}_${safeName.ifBlank { "save-file" }}")
        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Impossibile leggere il file selezionato" }
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        return destination.name
    }

    private fun copyOut(file: File, uri: Uri) {
        contentResolver.openOutputStream(uri, "w").use { output ->
            requireNotNull(output) { "Impossibile creare il file di destinazione" }
            file.inputStream().use { it.copyTo(output) }
        }
    }
}

@Composable
private fun GarageHome(
    backupDir: File,
    importFile: (Uri) -> String,
    exportFile: (File, Uri) -> Unit,
    deleteFile: (File) -> Unit
) {
    var files by remember { mutableStateOf(backupDir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()) }
    var pendingExport by remember { mutableStateOf<File?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { importFile(uri) }
                .onSuccess { message = "Backup importato: $it"; files = backupDir.listFiles()?.filter { f -> f.isFile }?.sortedByDescending { f -> f.lastModified() } ?: emptyList() }
                .onFailure { message = "Importazione non riuscita: ${it.localizedMessage}" }
        }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val file = pendingExport
        if (uri != null && file != null) {
            runCatching { exportFile(file, uri) }
                .onSuccess { message = "File esportato correttamente" }
                .onFailure { message = "Esportazione non riuscita: ${it.localizedMessage}" }
        }
        pendingExport = null
    }

    Column(
        Modifier.fillMaxSize().background(Bg).statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Archive, null, tint = Accent, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("SAVE GARAGE", fontSize = 12.sp, color = Muted, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Mobile", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Surface(color = Color(0xFF252239), shape = RoundedCornerShape(50)) {
                Text("BETA 0.1", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        Text("I tuoi salvataggi", fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Importa, conserva e riesporta copie dei tuoi file in modo locale.", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { importPicker.launch(arrayOf("*/*")) },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, null)
                Spacer(Modifier.width(8.dp))
                Text("Importa file")
            }
            OutlinedButton(
                onClick = { message = "I backup sono conservati nella memoria privata dell'app." },
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Security, null)
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("BACKUP LOCALI", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            Text("${files.size} file", color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        if (files.isEmpty()) {
            Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CloudDownload, null, tint = Muted, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Nessun backup", fontWeight = FontWeight.SemiBold)
                    Text("Importa un file per creare la prima copia.", color = Muted, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(files, key = { it.name }) { file ->
                    BackupCard(
                        file = file,
                        onExport = { pendingExport = file; exportPicker.launch(file.name.substringAfter('_', file.name)) },
                        onDelete = {
                            deleteFile(file)
                            files = backupDir.listFiles()?.filter { f -> f.isFile }?.sortedByDescending { f -> f.lastModified() } ?: emptyList()
                            message = "Backup eliminato"
                        }
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Surface(color = SurfaceDark, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("Solo gestione file", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("Questa versione crea copie locali e le esporta. Non legge né modifica il contenuto dei salvataggi.", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Progetto indipendente • GPL-3.0 • Crediti a NotHGM e contributori originali", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
        Spacer(Modifier.height(12.dp))
    }
    message?.let { msg ->
        AlertDialog(
            onDismissRequest = { message = null },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } },
            title = { Text("Save Garage Mobile") },
            text = { Text(msg) },
            containerColor = SurfaceDark
        )
    }
}

@Composable
private fun BackupCard(file: File, onExport: () -> Unit, onDelete: () -> Unit) {
    Surface(color = SurfaceDark, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Archive, null, tint = Accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(file.name.substringAfter('_', file.name), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${formatSize(file.length())}  •  ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(file.lastModified()))}", color = Muted, fontSize = 11.sp)
                }
                IconButton(onClick = onExport) { Icon(Icons.Rounded.FileUpload, "Esporta", tint = Accent) }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Elimina", tint = Muted) }
            }
            Text("SHA-256  ${sha256(file).take(20)}…", color = Muted, fontSize = 10.sp)
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
}

private fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
