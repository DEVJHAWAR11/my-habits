package com.devjhawar.myhabits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devjhawar.myhabits.R
import com.devjhawar.myhabits.data.Habit

@Composable
internal fun HabitEditorScreen(habit: Habit? = null, onBack: () -> Unit, onSave: (String, String) -> Unit) {
    var name by rememberSaveable(habit?.id) { mutableStateOf(habit?.name.orEmpty()) }
    var iconKey by rememberSaveable(habit?.id) { mutableStateOf(habit?.iconKey ?: HabitIcon.Book.key) }
    val dark = LocalDayformDark.current
    val paper = if (dark) Ink else Cream
    val ink = if (dark) Cream else Ink
    val nameLabel = stringResource(R.string.name)
    val canSave = name.isNotBlank()
    val save = { if (canSave) onSave(name, iconKey) }

    Column(
        Modifier.fillMaxSize().background(paper).navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        BlueHero(stringResource(if (habit == null) R.string.new_habit else R.string.edit_habit), onBack)
        HeaderSheet(paper) {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)) {
                Text(nameLabel, color = ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp)
                        .semantics { contentDescription = nameLabel },
                    textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = ink,
                        unfocusedTextColor = ink,
                        focusedBorderColor = ink,
                        unfocusedBorderColor = ink,
                        cursorColor = if (dark) Lime else Cobalt,
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                )
                DayformRule(ink, Modifier.padding(top = 18.dp, bottom = 13.dp))
                Text(stringResource(R.string.icon), color = ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Column(
                    Modifier.fillMaxWidth().padding(top = 13.dp).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    for (icons in HabitIcon.entries.chunked(3)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                            for (icon in icons) {
                                val selected = HabitIcon.fromKey(iconKey) == icon
                                val shape = RoundedCornerShape(19.dp)
                                Box(
                                    Modifier.weight(1f).aspectRatio(1.13f).clip(shape)
                                        .then(
                                            if (selected) Modifier.background(Cobalt)
                                            else Modifier.border(1.5.dp, ink, shape),
                                        )
                                        .selectable(selected, role = Role.RadioButton) { iconKey = icon.key },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HabitGlyph(
                                        icon,
                                        tint = if (selected) Cream else ink,
                                        modifier = Modifier.size(52.dp),
                                        contentDescription = stringResource(icon.label),
                                    )
                                }
                            }
                        }
                    }
                }

                DayformRule(ink, Modifier.padding(top = 20.dp, bottom = 16.dp))
                DayformPill(
                    onClick = save,
                    fill = if (dark) Lime else Ink,
                    ink = if (dark) Ink else Cream,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canSave,
                    minHeight = 53.dp,
                ) {
                    DisplayText(
                        stringResource(R.string.save_changes),
                        26.sp,
                        if (dark) Ink else Cream,
                    )
                }
            }
        }
    }
}
