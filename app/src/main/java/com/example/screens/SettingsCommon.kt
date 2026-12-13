package com.example.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.L

// Палитра приложения (одна на все экраны).
val BG = Color(0xFF12101c)
val CARD = Color(0xFF1c1830)
val CARD2 = Color(0xFF241f3d)
val LINE = Color(0xFF322b58)
val TX = Color(0xFFe8e4f7)
val MUT = Color(0xFF8f89b0)
val LAV = Color(0xFFb9a7f5)
val ROSE = Color(0xFFf48fb8)
val MINT = Color(0xFF8fd3b0)

/** Карточка с заголовком — базовый блок настроек. */
@Composable
fun SCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = CARD,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, LINE),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (title.isNotBlank()) {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TX)
                Spacer(modifier = Modifier.height(8.dp))
            }
            content()
        }
    }
}

/** Строка-пункт меню: иконка, название, подпись и переход внутрь. */
@Composable
fun MenuRow(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        color = CARD,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LINE),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = icon, fontSize = 20.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TX, maxLines = 1, softWrap = false)
                if (subtitle.isNotBlank()) {
                    Text(text = subtitle, fontSize = 11.sp, color = MUT)
                }
            }
            Text(text = "›", fontSize = 20.sp, color = LAV)
        }
    }
}

/** Шапка подэкрана с кнопкой «Назад». */
@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text("‹ " + L.t("back"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TX, maxLines = 1, softWrap = false)
    }
}

@Composable
fun SectionButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) LAV else CARD2)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false,
            color = if (selected) Color(0xFF1a1530) else TX,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun LField(label: String, value: String, onChange: (String) -> Unit, password: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 12.sp) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    )
    Spacer(modifier = Modifier.height(8.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dropdown(label: String, value: String, options: List<Pair<String, String>>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = !open }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 12.sp) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            shape = RoundedCornerShape(12.dp)
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { pair ->
                DropdownMenuItem(
                    text = { Text(pair.second) },
                    onClick = { onPick(pair.first); open = false }
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
fun FlagRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(text = label, fontSize = 13.sp, color = TX, modifier = Modifier.clickable { onChecked(!checked) })
    }
}

/** Список с заголовком: используется для длинных разделов. */
@Composable
fun <T> PagerList(
    header: @Composable () -> Unit,
    rows: List<T>,
    rowKey: (T) -> String,
    rowContent: @Composable (T) -> Unit,
    emptyText: String
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        item { header() }
        if (rows.isEmpty()) {
            item { Text(text = emptyText, color = MUT, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
        } else {
            items(rows.size) { index ->
                key(rowKey(rows[index])) { rowContent(rows[index]) }
            }
        }
    }
}

/** Пустой блок для экранов, которым нечего показать. */
@Composable
fun EmptyHint(text: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
        Text(text = text, fontSize = 12.sp, color = MUT)
    }
}

/** Кнопки «Копировать» и «Поделиться» для ссылки комнаты. */
@Composable
fun CopyShareRow(url: String) {
    val ctx = LocalContext.current
    BtnRow(spacing = 8.dp) {
        Button(
            onClick = {
                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("link", url))
            },
            colors = ButtonDefaults.buttonColors(containerColor = LAV)
        ) {
            Text(L.t("srv_copy"), color = Color(0xFF1a1530), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
        OutlinedButton(onClick = {
            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, url)
            }
            try { ctx.startActivity(android.content.Intent.createChooser(send, L.t("srv_share"))) } catch (e: Exception) { }
        }) {
            Text(L.t("srv_share"), color = TX, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
    }
}
