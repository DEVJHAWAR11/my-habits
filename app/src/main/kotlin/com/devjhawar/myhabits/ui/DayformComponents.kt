package com.devjhawar.myhabits.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devjhawar.myhabits.R

internal val ContentWidth = 520.dp

@Composable
internal fun DisplayText(
    text: String,
    size: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    lineHeight: TextUnit = size * 1.12f,
    horizontalScale: Float = 1f,
) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = Anton,
        fontWeight = FontWeight.Normal,
        fontSize = size,
        lineHeight = lineHeight,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = LocalTextStyle.current.copy(textGeometricTransform = TextGeometricTransform(scaleX = horizontalScale)),
    )
}

@Composable
internal fun BirdArt(body: Color, trail: Color, modifier: Modifier = Modifier, dashboardTrail: Boolean = false) {
    Box(modifier) {
        Image(
            painter = painterResource(if (dashboardTrail) R.drawable.ic_bird_trail_dashboard else R.drawable.ic_bird_trail),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(trail),
        )
        Image(
            painter = painterResource(R.drawable.ic_bird),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(body),
        )
    }
}

@Composable
internal fun BlueHero(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Box(Modifier.fillMaxWidth().then(modifier).background(Cobalt), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = ContentWidth).fillMaxWidth().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(onBack)
                Box(Modifier.weight(1f))
                actions()
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 14.dp)) {
                val size = (maxWidth.value * 0.226f).coerceIn(48f, 105f)
                val titleWidth = maxWidth * (if (title.length > 6) 0.75f else 0.64f)
                BirdArt(
                    body = Lime,
                    trail = Cream,
                    modifier = Modifier.align(Alignment.CenterEnd)
                        .fillMaxWidth(if (title.length > 6) 0.42f else 0.51f)
                        .height((size * 1.28f).dp),
                )
                DisplayText(
                    title,
                    (size * (if (title.length > 6) 0.91f else 1f)).sp,
                    Cream,
                    Modifier.align(Alignment.CenterStart).widthIn(max = titleWidth),
                    maxLines = if (title.length > 16) 2 else 1,
                    horizontalScale = 0.86f,
                )
            }
        }
    }
}

@Composable
internal fun HeaderSheet(paper: Color, content: @Composable () -> Unit) {
    val radius = 23.dp
    Box(
        Modifier.fillMaxWidth().drawBehind { drawRect(Cobalt, size = Size(size.width, radius.toPx())) },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier.widthIn(max = ContentWidth).fillMaxWidth()
                .background(paper, RoundedCornerShape(topStart = radius, topEnd = radius)),
        ) {
            content()
        }
    }
}

@Composable
internal fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = Cream)
    }
}

@Composable
internal fun DayformPill(
    onClick: () -> Unit,
    fill: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = minHeight),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = ink,
            disabledContainerColor = fill.copy(alpha = 0.38f),
            disabledContentColor = ink,
        ),
        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 4.dp),
        content = content,
    )
}

@Composable
internal fun DayformRule(color: Color, modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = 1.5.dp, color = color)
}

@Composable
internal fun <T> DayformSegments(
    choices: List<T>,
    selected: T,
    ink: Color,
    selectedFill: Color,
    selectedInk: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 42.dp,
    separate: Boolean = false,
    content: @Composable (T, Color) -> Unit,
) {
    Row(
        modifier.fillMaxWidth().clip(CircleShape).border(1.5.dp, ink, CircleShape).selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        choices.forEachIndexed { index, choice ->
            val active = choice == selected
            val shape = if (separate) RectangleShape else CircleShape
            Box(
                Modifier.weight(1f).heightIn(min = minHeight).clip(shape)
                    .background(if (active) selectedFill else Color.Transparent)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(choice) }),
                contentAlignment = Alignment.Center,
            ) {
                content(choice, if (active) selectedInk else ink)
            }
            if (separate && index < choices.lastIndex) {
                Box(Modifier.height(minHeight).width(1.5.dp).background(ink))
            }
        }
    }
}
