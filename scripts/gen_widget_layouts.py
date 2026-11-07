#!/usr/bin/env python3
"""Regenerates the three widget layouts and WidgetKeys.kt (key tables). Run from the project root:
       python scripts/gen_widget_layouts.py
Edit the KEY TABLES below, never the generated files."""
import os

RES = "app/src/main/res/layout"
KT = "app/src/main/java/com/patronhubdevs/patroncalc/widget/WidgetKeys.kt"

def K(label, key=None, style="w_key", w=1.0, size=18, desc=None):
    return dict(label=label, key=key or label, style=style, w=w, size=size, desc=desc)

U, O, N, E = "w_key_util", "w_key_op", "w_key", "w_key_eq"
DESC = {"⌫": "Backspace", "C": "Clear all", "CE": "Clear entry", "÷": "Divide", "×": "Multiply", "−": "Subtract",
        "√": "Square root", "±": "Change sign", "=": "Equals", "%": "Percent", "π": "Pi", "x²": "Square", "xʸ": "Power",
        "n!": "Factorial", "1/x": "Reciprocal", "DEG/RAD": "Angle mode", "CAT": "Next category", "FROM": "Next source unit",
        "TO": "Next target unit", "CATPREV": "Previous category", "CATLABEL": "Current category", "SWAP": "Swap units", "BASE": "Next number base", "BITS": "Next word size",
        "EXP": "Exponent", "CLR": "Clear all", "NOT": "Bitwise not"}

# ------------------------------ KEY TABLES ------------------------------
STD = [
    [K("(", style=U), K(")", style=U), K("CE", style=U), K("⌫", style=U)],
    [K("C", style=U), K("±", style=U), K("%", style=U), K("÷", style=O)],
    [K("7"), K("8"), K("9"), K("×", style=O)],
    [K("4"), K("5"), K("6"), K("−", style=O)],
    [K("1"), K("2"), K("3"), K("+", style=O)],
    [K("√", style=O), K("0"), K("."), K("=", style=E)],
]
SCI = [
    [K("DEG", "DEG/RAD", O, size=15), K("sin", style=O, size=15), K("cos", style=O, size=15), K("tan", style=O, size=15)],
    [K("π", style=O, size=15), K("e", style=O, size=15), K("log", style=O, size=15), K("ln", style=O, size=15)],
    [K("x²", style=O, size=15), K("xʸ", style=O, size=15), K("n!", style=O, size=15), K("1/x", style=O, size=15)],
]
PRG = [
    [K(h, style=O, size=14) for h in "ABCDEF"],
    [K("AND", style=O, size=12), K("OR", style=O, size=12), K("XOR", style=O, size=12), K("NOT", style=O, size=12),
     K("<<", style=O, size=13), K(">>", style=O, size=13)],
    [K("7", size=15), K("8", size=15), K("9", size=15), K("÷", "/", U, size=15), K("%", style=U, size=15), K("⌫", style=U, size=15)],
    [K("4", size=15), K("5", size=15), K("6", size=15), K("×", "*", U, size=15), K("−", "-", U, size=15), K("C", "CLR", U, size=15)],
    [K("1", size=15), K("2", size=15), K("3", size=15), K("+", style=U, size=15), K("±", style=U, size=15), K("CE", style=U, size=13)],
    [K("0", size=15), K("00", size=15), K("DEC", "BASE", O, size=11), K("64b", "BITS", O, size=11), K("=", style=E, w=2, size=17)],
]
ENG = [
    [K("◀", "CATPREV", U, w=0.9, size=16), K("Length", "CATLABEL", O, w=3.2, size=13), K("▶", "CAT", U, w=0.9, size=16)],
    [K("m", "FROM", O, w=1.2, size=14), K("⇄", "SWAP", U, w=0.8, size=16), K("km", "TO", O, w=1.2, size=14)],
    [K("7"), K("8"), K("9"), K("⌫", style=U)],
    [K("4"), K("5"), K("6"), K("±", style=U)],
    [K("1"), K("2"), K("3"), K("C", style=U)],
    [K("0", w=2), K("."), K("EXP", style=O, size=15)],
]

def esc(t): return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

def key_xml(id_, k):
    d = k["desc"] or DESC.get(k["key"]) or DESC.get(k["label"])
    cd = f'\n            android:contentDescription="{d}"' if d else ""
    return f'''        <TextView
            android:id="@+id/{id_}"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="{k["w"]}"
            android:layout_margin="2dp"
            android:background="@drawable/{k["style"]}"
            android:gravity="center"
            android:maxLines="1"
            android:text="{esc(k["label"])}"{cd}
            android:textColor="#F6F9FF"
            android:textSize="{k["size"]}sp"
            android:textStyle="bold" />
'''

def rows_xml(rows, prefix, row_weights=None):
    out = ""
    for r, cols in enumerate(rows):
        rw = (row_weights or {}).get(r, 1)
        out += f'    <LinearLayout\n        android:layout_width="match_parent"\n        android:layout_height="0dp"\n        android:layout_weight="{rw}"\n        android:orientation="horizontal">\n'
        for c, k in enumerate(cols):
            out += key_xml(f"w_{prefix}{r}{c}", k)
        out += "    </LinearLayout>\n"
    return out

def chip(id_, text, active):
    return f'''            <TextView
                android:id="@+id/{id_}"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginEnd="4dp"
                android:background="@drawable/{'w_key_eq' if active else 'w_key_op'}"
                android:contentDescription="{text} mode"
                android:paddingStart="8dp"
                android:paddingTop="4dp"
                android:paddingEnd="8dp"
                android:paddingBottom="4dp"
                android:text="{text}"
                android:textColor="#F6F9FF"
                android:textSize="11sp"
                android:textStyle="bold" />
'''

def tv(id_, text, size, color, extra=""):
    return f'''        <TextView
            android:id="@+id/{id_}"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="end"
            android:maxLines="1"
            android:text="{text}"
            android:textColor="{color}"
            android:textSize="{size}sp"{extra} />
'''

def layout(mode, disp_w, body, extras, sci_toggle=False):
    chips = chip("w_chip_std", "STD", mode == "std") + chip("w_chip_prg", "PRG", mode == "prg") + chip("w_chip_eng", "ENG", mode == "eng")
    sci = '''            <TextView
                android:id="@+id/w_sci_toggle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:background="@drawable/w_key_op"
                android:contentDescription="Show or hide scientific keys"
                android:paddingStart="8dp"
                android:paddingTop="4dp"
                android:paddingEnd="8dp"
                android:paddingBottom="4dp"
                android:text="SCI"
                android:textColor="#F6F9FF"
                android:textSize="11sp"
                android:textStyle="bold" />
''' if sci_toggle else ""
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- GENERATED by scripts/gen_widget_layouts.py ({mode}). Do not edit by hand. -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/w_widget_bg"
    android:orientation="vertical"
    android:padding="8dp"
    tools:ignore="HardcodedText">

    <LinearLayout
        android:id="@+id/w_display_area"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginBottom="4dp"
        android:layout_weight="{disp_w}"
        android:background="@drawable/w_display_bg"
        android:orientation="vertical"
        android:paddingStart="12dp"
        android:paddingTop="6dp"
        android:paddingEnd="12dp"
        android:paddingBottom="4dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center_vertical"
            android:orientation="horizontal">
{chips}            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1" />
{sci}        </LinearLayout>

        <TextView
            android:id="@+id/w_detail"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="2dp"
            android:ellipsize="end"
            android:gravity="end"
            android:maxLines="1"
            android:text="READY"
            android:textColor="#92A9CE"
            android:textSize="10sp" />

        <TextView
            android:id="@+id/w_result"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:autoSizeMaxTextSize="40sp"
            android:autoSizeMinTextSize="12sp"
            android:autoSizeStepGranularity="1sp"
            android:autoSizeTextType="uniform"
            android:gravity="end|center_vertical"
            android:maxLines="1"
            android:text="0"
            android:textColor="#F6F9FF"
            android:textStyle="bold" />
{extras}    </LinearLayout>

{body}</LinearLayout>
'''

def block(rows, prefix, weights=None): return rows_xml(rows, prefix, weights)

std_body = '''    <LinearLayout
        android:id="@+id/w_sci_block"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="3"
        android:orientation="vertical"
        android:visibility="gone">
''' + rows_xml(SCI, "s") + "    </LinearLayout>\n\n" + rows_xml(STD, "m")

prg_extras = "".join(tv(f"w_v_{n}", f"{n.upper()}  0", 10, "#92A9CE", '\n            android:ellipsize="start"\n            android:fontFamily="monospace"') for n in ("hex", "dec", "oct", "bin"))
eng_extras = tv("w_e_res", "= 0.001 km", 13, "#F6F9FF", '\n            android:ellipsize="end"\n            android:textStyle="bold"') + tv("w_e_eng", "", 11, "#92A9CE", '\n            android:ellipsize="end"')

os.makedirs(RES, exist_ok=True)
open(f"{RES}/widget_calculator.xml", "w").write(layout("std", 2.8, std_body, "", sci_toggle=True))
open(f"{RES}/widget_calculator_prog.xml", "w").write(layout("prg", 3.7, rows_xml(PRG, "p"), prg_extras))
open(f"{RES}/widget_calculator_eng.xml", "w").write(layout("eng", 3.2, rows_xml(ENG, "e", {0: 0.85, 1: 0.85}), eng_extras))

# ------------------------------ Kotlin tables ------------------------------
def table(rows, prefix):
    return "\n".join("        listOf(" + ", ".join(f'R.id.w_{prefix}{r}{c} to "{k["key"]}"' for c, k in enumerate(cols)) + ")," for r, cols in enumerate(rows))

def id_of(rows, prefix, key):
    for r, cols in enumerate(rows):
        for c, k in enumerate(cols):
            if k["key"] == key: return f"R.id.w_{prefix}{r}{c}"
    raise KeyError(key)

kt = f'''package com.patronhubdevs.patroncalc.widget

import com.patronhubdevs.patroncalc.R

/** Key tables. GENERATED by scripts/gen_widget_layouts.py together with the widget layouts; do not edit by hand. */
internal object WidgetKeys {{
    val STD: List<List<Pair<Int, String>>> = listOf(
{table(STD, "m")}
    )

    val SCI: List<List<Pair<Int, String>>> = listOf(
{table(SCI, "s")}
    )

    val PRG: List<List<Pair<Int, String>>> = listOf(
{table(PRG, "p")}
    )

    val ENG: List<List<Pair<Int, String>>> = listOf(
{table(ENG, "e")}
    )

    /** Keys whose label shows live state. */
    val ANGLE_KEY_ID = {id_of(SCI, "s", "DEG/RAD")}
    val BASE_KEY_ID = {id_of(PRG, "p", "BASE")}
    val BITS_KEY_ID = {id_of(PRG, "p", "BITS")}
    val CAT_KEY_ID = {id_of(ENG, "e", "CATLABEL")}
    val FROM_KEY_ID = {id_of(ENG, "e", "FROM")}
    val TO_KEY_ID = {id_of(ENG, "e", "TO")}

    const val KEY_SCI = "SCI"
    const val MODE_STD = "MODE_STD"
    const val MODE_PRG = "MODE_PRG"
    const val MODE_ENG = "MODE_ENG"

    val SCI_KEYS: Set<String> = SCI.flatten().map {{ it.second }}.toSet()

    /**
     * Allow-list of every key string (the receiver is exported, so anything else is ignored). The index doubles as the
     * PendingIntent request code: one code per distinct key string, shared across layouts on purpose.
     */
    val ALL_KEYS: List<String> =
        ((STD + SCI + PRG + ENG).flatten().map {{ it.second }} + KEY_SCI + MODE_STD + MODE_PRG + MODE_ENG).distinct()
}}
'''
open(KT, "w").write(kt)
print("generated 3 layouts + WidgetKeys.kt")
