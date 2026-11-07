@file:OptIn(ExperimentalFoundationApi::class)

package com.patronhubdevs.patroncalc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import com.patronhubdevs.patroncalc.R
import com.patronhubdevs.patroncalc.engine.CalcEngine
import com.patronhubdevs.patroncalc.engine.EngCategory
import com.patronhubdevs.patroncalc.engine.Engineering
import com.patronhubdevs.patroncalc.engine.FormulaResult
import com.patronhubdevs.patroncalc.engine.Formulas
import java.math.MathContext

private val MAIN_KEYS = listOf(
    listOf("(", ")", "CE", "⌫"), listOf("C", "±", "%", "÷"), listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("√", "0", ".", "="),
)
private val SCIENCE_KEYS = listOf(
    listOf("DEG/RAD", "sin", "cos", "tan"), listOf("π", "e", "log", "ln"), listOf("x²", "xʸ", "n!", "1/x"),
)
private val PROG_KEYS = listOf(
    listOf("A", "B", "C", "D", "E", "F"), listOf("AND", "OR", "XOR", "NOT", "<<", ">>"),
    listOf("7", "8", "9", "+", "-", "⌫"), listOf("4", "5", "6", "*", "/", "CLR"),
    listOf("1", "2", "3", "(", ")", "="), listOf("±", "0", "00", "%", "CE", "COPY"),
)
private val MODE_LABELS = listOf("Standard" to "standard", "Scientific" to "scientific", "Programmer" to "programmer", "Engineering" to "engineering")
private val STARTUP_LABELS = listOf("Last used mode" to "last") + MODE_LABELS
private const val SITE = "https://patronhubdevs.com"

@Composable
fun PatronCalcApp(vm: CalcViewModel) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val pal = remember(vm.theme, systemDark) { Themes.resolve(vm.theme, systemDark, context) }
    val scheme = if (pal.dark) darkColorScheme(
        primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.panel, onSurface = pal.text,
        onBackground = pal.text, onSurfaceVariant = pal.muted, outline = pal.border,
    ) else lightColorScheme(
        primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.panel, onSurface = pal.text,
        onBackground = pal.text, onSurfaceVariant = pal.muted, outline = pal.border,
    )
    MaterialTheme(colorScheme = scheme) {
        var showSettings by remember { mutableStateOf(false) }
        var showAbout by remember { mutableStateOf(false) }
        var showThemes by remember { mutableStateOf(false) }
        BackHandler(enabled = vm.historyOpen) { vm.toggleHistory() }

        Column(
            Modifier.fillMaxSize().background(pal.bg).safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Header(vm, pal, onTheme = { showThemes = true }, onSettings = { showSettings = true }, onAbout = { showAbout = true })
            DisplayPanel(vm, pal)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    vm.historyOpen -> HistoryPanel(vm, pal)
                    vm.mode == "programmer" -> ProgrammerBody(vm, pal)
                    vm.mode == "engineering" -> EngineeringBody(vm, pal)
                    else -> StandardBody(vm, pal)
                }
            }
        }
        if (showSettings) SettingsDialog(vm, pal, onPickTheme = { showThemes = true }) { showSettings = false }
        if (showThemes) ThemePickerDialog(vm, pal, systemDark) { showThemes = false }
        if (showAbout) AboutDialog(pal) { showAbout = false }
    }
}

// ------------------------------------------------------------------ header
@Composable
private fun Header(vm: CalcViewModel, pal: Palette, onTheme: () -> Unit, onSettings: () -> Unit, onAbout: () -> Unit) {
    var modeMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // The title gives way first (ellipsis), so the buttons can never be pushed off-screen.
        Text(
            "◈ PATRONCALC", color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        Box {
            HeaderButton("Mode ▾", pal, "Choose calculator mode") { modeMenu = true }
            DropdownMenu(expanded = modeMenu, onDismissRequest = { modeMenu = false }) {
                MODE_LABELS.forEach { (label, value) ->
                    DropdownMenuItem(
                        text = { Text(if (vm.mode == value) "$label  ✓" else label) },
                        onClick = { modeMenu = false; vm.selectMode(value) },
                    )
                }
            }
        }
        HeaderButton(if (vm.historyOpen) "Back" else "History", pal) { vm.toggleHistory() }
        Box {
            DotsButton(pal, "More options") { moreMenu = true }
            DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Theme") },
                    onClick = { moreMenu = false; onTheme() },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Settings") },
                    onClick = { moreMenu = false; onSettings() },
                )
                DropdownMenuItem(
                    text = { Text("About") },
                    onClick = { moreMenu = false; onAbout() },
                )
            }
        }
    }
}

// ----------------------------------------------------------------- display
@Composable
private fun DisplayPanel(vm: CalcViewModel, pal: Palette) {
    val shape = RoundedCornerShape(17.dp)
    val text = vm.displayText
    val size = when {
        text.length <= 10 -> 44.sp
        text.length <= 15 -> 38.sp
        text.length <= 22 -> 28.sp
        text.length <= 36 -> 22.sp
        else -> 17.sp
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(pal.panel, lerp(pal.panel, pal.accent, 0.10f))))
            .border(1.dp, pal.border, shape)
            .combinedClickable(onClick = {}, onLongClickLabel = "Copy to clipboard", onLongClick = { vm.copyDisplay() })
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Text(vm.detailText, color = pal.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text, color = pal.text, fontSize = size, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End, maxLines = 3, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(vm.memoryFlag.ifEmpty { " " }, color = pal.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ------------------------------------------------------- standard + science
@Composable
private fun ColumnScope.KeyRow(tight: Boolean, content: @Composable RowScope.() -> Unit) {
    val m = if (tight) Modifier.fillMaxWidth().height(52.dp) else Modifier.fillMaxWidth().weight(1f)
    Row(m, horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun StandardBody(vm: CalcViewModel, pal: Palette) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tight = maxHeight < 440.dp
        val base = if (tight) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()
        Column(base, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("MC", "MR", "M+", "M−", "MS").forEach { k ->
                    CalcKey(k, pal, Modifier.weight(1f).fillMaxHeight(), fontSize = 13.sp) { vm.memoryPress(k) }
                }
            }
            if (vm.mode == "scientific") {
                SCIENCE_KEYS.forEach { row ->
                    Row(Modifier.fillMaxWidth().height(42.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { k ->
                            CalcKey(
                                if (k == "DEG/RAD") vm.angleMode else k, pal, Modifier.weight(1f).fillMaxHeight(),
                                kind = KeyKind.SCIENCE, fontSize = 15.sp,
                                description = if (k == "DEG/RAD") "Angle mode, currently ${vm.angleMode}" else null,
                            ) { vm.scientificPress(k) }
                        }
                    }
                }
            }
            MAIN_KEYS.forEach { row ->
                KeyRow(tight) {
                    row.forEach { k ->
                        val kind = when (k) {
                            "=" -> KeyKind.EQUALS
                            "÷", "×", "−", "+", "√" -> KeyKind.OPERATOR
                            "C", "CE", "⌫", "±", "%", "(", ")" -> KeyKind.UTILITY
                            else -> KeyKind.NORMAL
                        }
                        CalcKey(
                            k, pal, Modifier.weight(1f).fillMaxHeight(), kind,
                            description = when (k) { "⌫" -> "Backspace"; "C" -> "Clear all"; "CE" -> "Clear entry"; "÷" -> "Divide"; "×" -> "Multiply"; "−" -> "Subtract"; "√" -> "Square root"; "±" -> "Change sign"; "=" -> "Equals"; else -> null },
                        ) { vm.press(k) }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------- programmer
@Composable
private fun ProgrammerBody(vm: CalcViewModel, pal: Palette) {
    val values = vm.progDisplay()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(42.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("HEX", "DEC", "OCT", "BIN").forEach { b ->
                CalcKey(b, pal, Modifier.weight(1f).fillMaxHeight(), KeyKind.SCIENCE, 14.sp, selected = vm.progBase == b) { vm.programmerSetBase(b) }
            }
        }
        Row(Modifier.fillMaxWidth().height(42.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(8, 16, 32, 64).forEach { bits ->
                CalcKey("$bits-bit", pal, Modifier.weight(1f).fillMaxHeight(), KeyKind.SCIENCE, 14.sp, selected = vm.progBits == bits) { vm.programmerSetBits(bits) }
            }
        }
        listOf("HEX", "DEC", "OCT", "BIN").forEach { b ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(b, color = pal.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(40.dp))
                SelectionContainer(Modifier.weight(1f)) {
                    Text(
                        values.getValue(b), color = pal.muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                        maxLines = 1, softWrap = false, modifier = Modifier.horizontalScroll(rememberScrollState()),
                    )
                }
            }
        }
        val valid = vm.validDigits
        PROG_KEYS.forEach { row ->
            Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { k ->
                    val isDigit = k.length == 1 && k[0] in "0123456789ABCDEF"
                    CalcKey(
                        if (k == "CLR") "C" else k, pal, Modifier.weight(1f).fillMaxHeight(),
                        if (k == "=") KeyKind.EQUALS else KeyKind.SCIENCE, 15.sp,
                        enabled = !isDigit || k in valid,
                        description = if (k == "CLR") "Clear all" else null,
                    ) { vm.programmerPress(k) }
                }
            }
        }
    }
}

// ------------------------------------------------------------- engineering
private val ENG_KEYS = listOf(
    listOf("7", "8", "9", "⌫"), listOf("4", "5", "6", "±"), listOf("1", "2", "3", "C"), listOf("0", ".", "EXP", "COPY"),
)

@Composable
private fun EngineeringBody(vm: CalcViewModel, pal: Palette) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKey("CONVERT", pal, Modifier.weight(1f).fillMaxHeight(), KeyKind.SCIENCE, 12.sp, selected = vm.engTab == "convert") { vm.selectEngTab("convert") }
            CalcKey("FORMULAS", pal, Modifier.weight(1f).fillMaxHeight(), KeyKind.SCIENCE, 12.sp, selected = vm.engTab == "formulas") { vm.selectEngTab("formulas") }
            CalcKey("CONSTANTS", pal, Modifier.weight(1f).fillMaxHeight(), KeyKind.SCIENCE, 12.sp, selected = vm.engTab == "constants") { vm.selectEngTab("constants") }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (vm.engTab) {
                "formulas" -> FormulasPanel(vm, pal)
                "constants" -> ConstantsPanel(vm, pal)
                else -> ConvertPanel(vm, pal)
            }
        }
    }
}

@Composable
private fun UnitPicker(category: EngCategory, selected: Int, pal: Palette, modifier: Modifier, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val unit = category.units[selected]
    Box(modifier) {
        CalcKey("${unit.symbol} ▾", pal, Modifier.fillMaxSize(), KeyKind.OPERATOR, 16.sp, description = "Unit: ${unit.name}") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            category.units.forEachIndexed { i, u ->
                DropdownMenuItem(text = { Text("${u.symbol} — ${u.name}") }, onClick = { open = false; onSelect(i) })
            }
        }
    }
}

@Composable
private fun CategoryPicker(vm: CalcViewModel, pal: Palette) {
    var open by remember { mutableStateOf(false) }
    val indexByName = remember { Engineering.categories.withIndex().associate { it.value.name to it.index } }
    Box(Modifier.fillMaxWidth().height(46.dp)) {
        CalcKey(
            "${Engineering.categories[vm.engCategory].name} ▾", pal, Modifier.fillMaxSize(), KeyKind.SCIENCE, 16.sp,
            description = "Choose conversion category",
        ) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Engineering.categoryGroups.forEach { (title, names) ->
                Text(
                    title.uppercase(), color = pal.muted, fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp),
                )
                names.forEach { name ->
                    val index = indexByName.getValue(name)
                    DropdownMenuItem(
                        text = { Text(if (index == vm.engCategory) "✓  $name" else "     $name") },
                        onClick = { open = false; vm.engSelectCategory(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ConvertPanel(vm: CalcViewModel, pal: Palette) {
    val category = Engineering.categories[vm.engCategory]
    val toUnit = category.units[vm.engTo]
    val shape = RoundedCornerShape(17.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tight = maxHeight < 470.dp
        val base = if (tight) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()
        Column(base, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryPicker(vm, pal)
            Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UnitPicker(category, vm.engFrom, pal, Modifier.weight(1f).fillMaxHeight()) { vm.engSelectFrom(it) }
                CalcKey("⇄", pal, Modifier.width(52.dp).fillMaxHeight(), KeyKind.UTILITY, 18.sp, description = "Swap units") { vm.engSwap() }
                UnitPicker(category, vm.engTo, pal, Modifier.weight(1f).fillMaxHeight()) { vm.engSelectTo(it) }
            }
            val r = vm.engResult
            Column(
                Modifier.fillMaxWidth().heightIn(min = 76.dp).clip(shape).background(pal.panel).border(1.dp, pal.border, shape)
                    .padding(horizontal = 14.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center,
            ) {
                if (r.value != null) {
                    Text(
                        "= ${CalcEngine.formatNumber(r.value)} ${toUnit.symbol}", color = pal.text, fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End,
                    )
                    Text("ENG  ${Engineering.engineeringNotation(r.value)} ${toUnit.symbol}", color = pal.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Text(r.error ?: "", color = pal.muted, fontSize = 14.sp)
                }
            }
            ENG_KEYS.forEach { row ->
                KeyRow(tight) {
                    row.forEach { k ->
                        val kind = when (k) { "C", "⌫", "±" -> KeyKind.UTILITY; "EXP", "COPY" -> KeyKind.OPERATOR; else -> KeyKind.NORMAL }
                        CalcKey(
                            k, pal, Modifier.weight(1f).fillMaxHeight(), kind, if (kind == KeyKind.OPERATOR) 15.sp else 20.sp,
                            description = when (k) { "⌫" -> "Backspace"; "C" -> "Clear"; "±" -> "Change sign"; "EXP" -> "Exponent"; "COPY" -> "Copy result"; else -> null },
                        ) { vm.engPress(k) }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- formulas
@Composable
private fun FormulaPicker(vm: CalcViewModel, pal: Palette) {
    var open by remember { mutableStateOf(false) }
    val f = vm.formulaDef
    Box(Modifier.fillMaxWidth().height(46.dp)) {
        CalcKey("${f.name} ▾", pal, Modifier.fillMaxSize(), KeyKind.OPERATOR, 15.sp, description = "Choose formula") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Formulas.all.withIndex().filter { it.value.group == f.group }.forEach { (i, fm) ->
                DropdownMenuItem(text = { Text(fm.name) }, onClick = { open = false; vm.formulaSelect(i) })
            }
        }
    }
}

@Composable
private fun VarUnitPicker(category: EngCategory, selected: Int, pal: Palette, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val unit = category.units[selected]
    Box {
        CalcKey("${unit.symbol} ▾", pal, Modifier.width(84.dp).height(38.dp), KeyKind.OPERATOR, 13.sp, description = "Unit: ${unit.name}") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            category.units.forEachIndexed { i, u ->
                DropdownMenuItem(text = { Text("${u.symbol} — ${u.name}") }, onClick = { open = false; onSelect(i) })
            }
        }
    }
}

@Composable
private fun VariableRow(vm: CalcViewModel, pal: Palette, index: Int) {
    val v = vm.formulaDef.vars[index]
    val isTarget = vm.formulaTarget == index
    val isActive = vm.formulaActive == index
    val category = v.quantity?.let { Engineering.quantity(it) }
    val r = vm.formulaResult
    val shape = RoundedCornerShape(12.dp)
    val valueText = if (isTarget)
        (r as? FormulaResult.Value)?.let { CalcEngine.formatNumber(it.value.round(MathContext(12))) } ?: "—"
    else vm.formulaInput(index).ifEmpty { "—" }
    val highlighted = isActive || isTarget
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(shape)
            .background(if (isTarget) pal.op else pal.button)
            .border(if (highlighted) 2.dp else 1.dp, if (highlighted) pal.accent else pal.border, shape)
            .clickable(enabled = !isTarget, role = Role.Button, onClickLabel = "Type ${v.name}") { vm.formulaSelectActive(index) }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).border(2.dp, pal.accent, CircleShape)
                .background(if (isTarget) pal.accent else Color.Transparent)
                .clickable(role = Role.RadioButton, onClickLabel = "Solve for ${v.name}") { vm.formulaSelectTarget(index) },
            contentAlignment = Alignment.Center,
        ) {
            if (isTarget) Text("?", color = pal.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.width(78.dp)) {
            Text(v.symbol, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(v.name, color = pal.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            valueText, color = pal.text, fontSize = 17.sp, fontFamily = FontFamily.Monospace, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f),
        )
        if (category != null) {
            Spacer(Modifier.width(8.dp))
            VarUnitPicker(category, vm.formulaUnit(index), pal) { vm.formulaSelectUnit(index, it) }
        }
    }
}

@Composable
private fun FormulasPanel(vm: CalcViewModel, pal: Palette) {
    val f = vm.formulaDef
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Formulas.groups.forEach { g ->
                CalcKey(g, pal, Modifier.height(38.dp), KeyKind.SCIENCE, 13.sp, selected = g == f.group, hPad = 14.dp) {
                    vm.formulaSelect(Formulas.all.indexOfFirst { it.group == g })
                }
            }
        }
        FormulaPicker(vm, pal)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(pal.panel).border(1.dp, pal.border, shape).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(f.equation, color = pal.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text("Tap the circle to choose the unknown. Tap a row to type its value.", color = pal.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
        f.vars.indices.forEach { VariableRow(vm, pal, it) }
        ENG_KEYS.forEach { row ->
            Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    val kind = when (k) { "C", "⌫", "±" -> KeyKind.UTILITY; "EXP", "COPY" -> KeyKind.OPERATOR; else -> KeyKind.NORMAL }
                    CalcKey(
                        k, pal, Modifier.weight(1f).fillMaxHeight(), kind, if (kind == KeyKind.OPERATOR) 15.sp else 20.sp,
                        description = when (k) { "⌫" -> "Backspace"; "C" -> "Clear value"; "±" -> "Change sign"; "EXP" -> "Exponent"; "COPY" -> "Copy result"; else -> null },
                    ) { vm.formulaPress(k) }
                }
            }
        }
    }
}

@Composable
private fun ConstantsPanel(vm: CalcViewModel, pal: Palette) {
    val shape = RoundedCornerShape(17.dp)
    Column(
        Modifier.fillMaxSize().clip(shape).background(pal.panel).border(1.dp, pal.border, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Tap a constant to insert it into the Scientific calculator.", color = pal.muted, fontSize = 12.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(Engineering.constants) { k ->
                val s = RoundedCornerShape(12.dp)
                Row(
                    Modifier.fillMaxWidth().clip(s).background(pal.button).border(1.dp, pal.border, s)
                        .clickable(role = Role.Button, onClickLabel = "Insert into calculator") { vm.useConstant(k) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(k.symbol, color = pal.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(k.name, color = pal.muted, fontSize = 12.sp, maxLines = 2)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(k.value, color = pal.text, fontSize = 13.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                        Text(k.unit, color = pal.muted, fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- history
@Composable
private fun HistoryPanel(vm: CalcViewModel, pal: Palette) {
    val shape = RoundedCornerShape(17.dp)
    Column(
        Modifier.fillMaxSize().clip(shape).background(pal.panel).border(1.dp, pal.border, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("CALCULATION HISTORY", color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            HeaderButton("Clear", pal) { vm.clearHistory() }
        }
        if (vm.entries.isEmpty()) {
            Text("No calculations yet.", color = pal.muted, fontSize = 13.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(vm.entries.asReversed().toList()) { (expr, result) ->
                    val s = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.fillMaxWidth().clip(s).background(pal.button).border(1.dp, pal.border, s)
                            .clickable(role = Role.Button, onClickLabel = "Reuse result") { vm.recall(result) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(pretty(expr), color = pal.muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("= $result", color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- settings
@Composable
private fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 14.sp)
    }
}

@Composable
private fun SectionLabel(text: String, pal: Palette) {
    Text(text, fontSize = 11.sp, color = pal.muted, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SettingsDialog(vm: CalcViewModel, pal: Palette, onPickTheme: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.panel,
        titleContentColor = pal.text,
        textContentColor = pal.text,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SectionLabel("APPEARANCE", pal)
                InfoRow("Theme", "${Themes.nameOf(vm.theme)}  ›", pal) { onPickTheme() }
                Spacer(Modifier.height(12.dp))
                SectionLabel("STARTUP MODE", pal)
                STARTUP_LABELS.forEach { (label, value) -> RadioRow(label, vm.startupMode == value) { vm.updateStartupMode(value) } }
                Spacer(Modifier.height(12.dp))
                SectionLabel("DISPLAY", pal)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Keep screen on while open", fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = vm.keepScreenOn, onCheckedChange = { vm.updateKeepScreenOn(it) })
                }
            }
        },
    )
}

@Composable
private fun InfoRow(label: String, value: String, pal: Palette, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, color = pal.muted, modifier = Modifier.width(88.dp))
        Text(
            value, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            color = if (onClick != null) pal.accent else pal.text, modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AboutDialog(pal: Palette, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val version = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "Version ${info.versionName ?: ""} (${PackageInfoCompat.getLongVersionCode(info)})"
        } catch (e: Exception) {
            ""
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.panel,
        titleContentColor = pal.text,
        textContentColor = pal.text,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_art),
                    contentDescription = "PatronCalc logo",
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                )
                Spacer(Modifier.height(10.dp))
                Text("PatronCalc", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(version, fontSize = 12.sp, color = pal.muted)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Standard · Scientific · Programmer · Engineering",
                    fontSize = 12.sp, color = pal.muted, textAlign = TextAlign.Center,
                )
                HorizontalDivider(Modifier.padding(vertical = 14.dp))
                Column(Modifier.fillMaxWidth()) {
                    InfoRow("Developer", "Marco Polo", pal)
                    InfoRow("Publisher", "PatronhubDevs IT Services", pal)
                    InfoRow("Website", "patronhubdevs.com", pal) { uri.openUri(SITE) }
                    InfoRow("License", "MIT", pal)
                }
                HorizontalDivider(Modifier.padding(vertical = 14.dp))
                Text(
                    "Fully offline: no permissions and no network access. Your history and settings stay on this device. " +
                        "Expressions are parsed by a restricted engine; nothing is ever evaluated as code.",
                    fontSize = 12.sp, color = pal.muted, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Built with Kotlin and Jetpack Compose (Apache License 2.0).",
                    fontSize = 11.sp, color = pal.muted, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text("© 2026 PatronhubDevs IT Services", fontSize = 11.sp, color = pal.muted, textAlign = TextAlign.Center)
            }
        },
    )
}

@Composable
private fun ThemePickerDialog(vm: CalcViewModel, pal: Palette, systemDark: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.panel,
        titleContentColor = pal.text,
        textContentColor = pal.text,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Theme", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Themes.available().forEach { t ->
                    // Each card is painted in its own theme, so the list doubles as a live preview.
                    val p = Themes.resolve(t.id, systemDark, context)
                    val selected = vm.theme == t.id
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(p.bg)
                            .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.border, shape)
                            .selectable(selected = selected, role = Role.RadioButton) { vm.updateTheme(t.id) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(t.note, color = p.muted, fontSize = 11.sp, maxLines = 2)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(p.panel, p.op, p.accent).forEach { swatch ->
                                Box(Modifier.size(18.dp).clip(CircleShape).background(swatch).border(1.dp, p.border, CircleShape))
                            }
                            if (selected) Text("✓", color = p.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        },
    )
}
