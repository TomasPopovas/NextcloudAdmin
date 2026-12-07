package ru.tomas.ncadmin.ui.theme

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ───────────────────────── Пространство и слои ─────────────────────────

/** Сколько места снизу оставить под плавающую навигацию (задаёт оболочка). */
val LocalBottomReserve = staticCompositionLocalOf { 24.dp }

enum class GlassLevel { L1, L2, STRONG, DIALOG }

/**
 * Атмосферный фон: графит и три медленно дрейфующих световых пятна.
 * Анимация читается только в фазе рисования, поэтому не вызывает рекомпозиций.
 */
@Composable
fun GlassBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = Glass.colors
    val t = rememberInfiniteTransition(label = "bg")
    val a = t.animateFloat(0f, 1f, infiniteRepeatable(tween(22000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a")
    val b = t.animateFloat(0f, 1f, infiniteRepeatable(tween(29000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    Box(modifier.fillMaxSize().background(p.bg)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val m = maxOf(w, h)
            val av = a.value
            val bv = b.value
            blob(p.blobA, Offset(w * (0.02f + 0.14f * av), h * (0.02f + 0.07f * bv)), m * 0.55f)
            blob(p.blobB, Offset(w * (1.02f - 0.16f * bv), h * (0.46f + 0.08f * av)), m * 0.58f)
            blob(p.blobC, Offset(w * (0.28f + 0.16f * bv), h * (1.04f - 0.06f * av)), m * 0.50f)
        }
        content()
    }
}

private fun DrawScope.blob(c: Color, center: Offset, r: Float) {
    drawCircle(
        brush = Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), center = center, radius = r),
        radius = r,
        center = center,
    )
}

/**
 * Стеклянная поверхность: полупрозрачная заливка, блик сверху и светлая кромка.
 * [borderColor] заменяет кромку (фокус, ошибка); [tint] — заливку.
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    level: GlassLevel = GlassLevel.L2,
    tint: Color? = null,
    borderColor: Color? = null,
    elevated: Boolean = level == GlassLevel.STRONG || level == GlassLevel.DIALOG,
): Modifier {
    val p = Glass.colors
    val fill = tint ?: when (level) {
        GlassLevel.L1 -> p.l1
        GlassLevel.L2 -> p.l2
        GlassLevel.STRONG -> p.strong
        GlassLevel.DIALOG -> p.dialog
    }
    val base = if (elevated) this.shadow(20.dp, shape, ambientColor = p.shadow, spotColor = p.shadow) else this
    val border = if (borderColor != null) {
        Modifier.border(BorderStroke(1.5.dp, borderColor), shape)
    } else {
        Modifier.border(BorderStroke(1.dp, Brush.verticalGradient(listOf(p.borderTop, p.borderBottom))), shape)
    }
    return base
        .clip(shape)
        .background(fill)
        .background(Brush.verticalGradient(listOf(p.sheen, Color.Transparent), endY = 260f))
        .then(border)
}

/** Нажатие с пружинным сжатием; без [onClick] модификатор ничего не делает. */
@Composable
fun Modifier.pressable(onClick: (() -> Unit)?, enabled: Boolean = true, scaleDown: Float = 0.97f): Modifier {
    if (onClick == null) return this
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "press",
    )
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

// ───────────────────────── Контейнеры ─────────────────────────

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(26.dp),
    level: GlassLevel = GlassLevel.L2,
    tint: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .pressable(onClick)
            .glass(shape, level, tint, borderColor)
            .padding(contentPadding),
        content = content,
    )
}

/** Группа строк в одной стеклянной карточке, с подписью над ней. */
@Composable
fun GlassSection(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = Glass.colors
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = p.text3,
                modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
            )
        }
        GlassCard(contentPadding = PaddingValues(vertical = 4.dp), content = content)
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier, inset: Dp = 16.dp) {
    HorizontalDivider(modifier.padding(start = inset), thickness = 1.dp, color = Glass.colors.hair)
}

@Composable
fun GlassListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    titleColor: Color? = null,
    subtitleMaxLines: Int = 2,
) {
    val p = Glass.colors
    Row(
        modifier
            .fillMaxWidth()
            .pressable(onClick, scaleDown = 0.985f)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = titleColor ?: p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.text3, maxLines = subtitleMaxLines, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

// ───────────────────────── Элементы ─────────────────────────

enum class Tone { Accent, Danger, Success, Warning, Neutral }

@Composable
private fun toneColors(tone: Tone): Pair<Color, Color> {
    val p = Glass.colors
    return when (tone) {
        Tone.Accent -> p.accentSoft to p.accentText
        Tone.Danger -> p.dangerSoft to p.danger
        Tone.Success -> p.successSoft to p.success
        Tone.Warning -> p.warningSoft to p.warning
        Tone.Neutral -> p.track to p.text2
    }
}

@Composable
fun StatusPill(text: String, tone: Tone = Tone.Accent, modifier: Modifier = Modifier) {
    val (bg, fg) = toneColors(tone)
    Text(
        text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
        maxLines = 1,
        modifier = modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun IconBadge(icon: ImageVector, tone: Tone = Tone.Accent, size: Dp = 38.dp, modifier: Modifier = Modifier) {
    val (bg, fg) = toneColors(tone)
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(size * 0.52f))
    }
}

private val AvatarBrushes = listOf(
    listOf(Color(0xFF7CC4FF), Color(0xFF9C8CFF)),
    listOf(Color(0xFFFFB4BC), Color(0xFFC9B8FF)),
    listOf(Color(0xFF8FE3D2), Color(0xFF7CC4FF)),
    listOf(Color(0xFFFFD59A), Color(0xFFFFA9C0)),
    listOf(Color(0xFFB8C4FF), Color(0xFF8FE3D2)),
)

fun initialsOf(name: String): String =
    name.split(' ', '.', '_', '-').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

@Composable
fun Avatar(name: String, seed: String = name, size: Dp = 44.dp, shape: Shape = CircleShape, dimmed: Boolean = false) {
    val colors = AvatarBrushes[(seed.hashCode() and 0x7fffffff) % AvatarBrushes.size]
    Box(
        Modifier.size(size).alpha(if (dimmed) 0.55f else 1f).clip(shape).background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(name),
            color = Color(0xFF07131F),
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp,
        )
    }
}

enum class ButtonKind { Primary, Secondary, Danger, Ghost }

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val p = Glass.colors
    val shape = RoundedCornerShape(16.dp)
    val fg = when (kind) {
        ButtonKind.Primary -> p.accentInk
        ButtonKind.Secondary -> p.text
        ButtonKind.Danger -> p.danger
        ButtonKind.Ghost -> p.accent
    }
    val surface = when (kind) {
        ButtonKind.Primary -> Modifier
            .shadow(12.dp, shape, ambientColor = p.accent, spotColor = p.accent)
            .clip(shape)
            .background(p.accent)
            .background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color.Transparent)))
        ButtonKind.Secondary -> Modifier.glass(shape, GlassLevel.L2)
        ButtonKind.Danger -> Modifier.clip(shape).background(p.dangerSoft).border(1.dp, p.danger.copy(alpha = 0.35f), shape)
        ButtonKind.Ghost -> Modifier.clip(shape)
    }
    Row(
        modifier
            .heightIn(min = 50.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .pressable(if (enabled && !loading) onClick else null)
            .then(surface)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color? = null,
    enabled: Boolean = true,
) {
    val p = Glass.colors
    Box(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.45f)
            .pressable(if (enabled) onClick else null, scaleDown = 0.92f)
            .glass(CircleShape, GlassLevel.L2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint ?: p.text, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun GlassFab(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = Glass.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .size(58.dp)
            .pressable(onClick, scaleDown = 0.9f)
            .shadow(16.dp, shape, ambientColor = p.accent, spotColor = p.accent)
            .clip(shape)
            .background(p.accent)
            .background(Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color.Transparent))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = p.accentInk, modifier = Modifier.size(26.dp))
    }
}

/** Переключатель с пружинным бегунком. Сигнатура совместима с Material Switch. */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = Glass.colors
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.6f, stiffness = 420f), label = "knob")
    val track by animateColorAsState(if (checked) p.accent else p.track, label = "track")
    val interactive = onCheckedChange != null && enabled
    Box(
        modifier
            .size(width = 50.dp, height = 30.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CircleShape)
            .background(track)
            .then(
                if (interactive) Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = { onCheckedChange?.invoke(it) })
                else Modifier,
            )
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** Сегментный фильтр: стеклянная капля перетекает к выбранному пункту. */
@Composable
fun GlassSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = Glass.colors
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), GlassLevel.L2)
            .padding(4.dp),
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.72f, stiffness = 380f), label = "seg")
        Box(
            Modifier
                .offset(x = x)
                .width(w)
                .height(38.dp)
                .shadow(if (p.isDark) 0.dp else 4.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(if (p.isDark) Color(0x29FFFFFF) else Color(0xF7FFFFFF)),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, label ->
                val fg by animateColorAsState(if (i == selected) p.text else p.text3, label = "segfg")
                Box(
                    Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun GlassSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val p = Glass.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .glass(RoundedCornerShape(18.dp), GlassLevel.L2)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = p.text3, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = p.text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.text),
                cursorBrush = SolidColor(p.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = L.s(R.string.action_clear),
                tint = p.text3,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable { onValueChange("") }.padding(4.dp),
            )
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    isError: Boolean = false,
    supporting: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = Glass.colors
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val labelColor = when {
        isError -> p.danger
        focused -> p.accent
        else -> p.text3
    }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.55f)
                .glass(
                    RoundedCornerShape(18.dp),
                    GlassLevel.L2,
                    borderColor = when {
                        isError -> p.danger.copy(alpha = 0.7f)
                        focused -> p.accent.copy(alpha = 0.7f)
                        else -> null
                    },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = labelColor)
                Spacer(Modifier.height(2.dp))
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = p.text3.copy(alpha = 0.7f), maxLines = 1)
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        singleLine = singleLine,
                        minLines = minLines,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.text),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        visualTransformation = visualTransformation,
                        interactionSource = src,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        if (supporting != null) {
            Text(
                supporting,
                style = MaterialTheme.typography.labelSmall,
                color = if (isError) p.danger else p.text3,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp, end = 16.dp),
            )
        }
    }
}

// ───────────────────────── Заголовки ─────────────────────────

/** Верхняя панель; параметры совпадают с Material TopAppBar, чтобы заменить её один к одному. */
@Composable
fun GlassTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val p = Glass.colors
    CompositionLocalProvider(LocalContentColor provides p.text) {
        Row(
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon()
            Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = actions)
        }
    }
}

/** Крупный заголовок раздела верхнего уровня. */
@Composable
fun LargeHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val p = Glass.colors
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(eyebrow, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp), color = p.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.text3, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

// ───────────────────────── Обратная связь ─────────────────────────

@Composable
fun GlassToast(message: String, modifier: Modifier = Modifier) {
    val p = Glass.colors
    Row(
        modifier
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(18.dp), GlassLevel.STRONG)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(p.accentSoft), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = p.accent, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = p.text)
    }
}

/** SnackbarHost со стеклянными уведомлениями. */
@Composable
fun GlassSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState, modifier) { data -> GlassToast(data.visuals.message) }
}

@Composable
fun GlassSkeletonList(modifier: Modifier = Modifier, rows: Int = 6) {
    val p = Glass.colors
    val t = rememberInfiniteTransition(label = "sk")
    val a = t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "ska")
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(rows) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = a.value }
                    .glass(RoundedCornerShape(22.dp), GlassLevel.L1)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(p.track))
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(150.dp).height(12.dp).clip(CircleShape).background(p.track))
                    Box(Modifier.width(96.dp).height(10.dp).clip(CircleShape).background(p.hair))
                }
            }
        }
    }
}

@Composable
fun GlassEmpty(text: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.Inbox) {
    val p = Glass.colors
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(icon, Tone.Neutral, size = 56.dp)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.text2)
    }
}

@Composable
fun GlassError(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    val p = Glass.colors
    Box(modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
        GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.WarningAmber, Tone.Danger)
                Spacer(Modifier.width(14.dp))
                Text(L.s(R.string.error_title), style = MaterialTheme.typography.titleMedium, color = p.text)
            }
            Spacer(Modifier.height(10.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = p.text2)
            if (onRetry != null) {
                Spacer(Modifier.height(16.dp))
                GlassButton(L.s(R.string.action_retry_short), onRetry, kind = ButtonKind.Secondary, icon = Icons.Rounded.Refresh)
            }
        }
    }
}

// ───────────────────────── Навигация ─────────────────────────

data class NavItem(val label: String, val icon: ImageVector)

/** Плавающая нижняя панель телефона; активный пункт подсвечивает перетекающая капля. */
@Composable
fun FloatingNavBar(items: List<NavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = Glass.colors
    BoxWithConstraints(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(70.dp)
            .glass(RoundedCornerShape(28.dp), GlassLevel.STRONG)
            .padding(6.dp),
    ) {
        val w = maxWidth / items.size.coerceAtLeast(1)
        val x by animateDpAsState(w * selected.coerceAtLeast(0), spring(dampingRatio = 0.72f, stiffness = 360f), label = "nav")
        if (selected >= 0) {
            Box(
                Modifier
                    .offset(x = x)
                    .width(w)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(p.accentSoft),
            )
        }
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, item ->
                val fg by animateColorAsState(if (i == selected) p.accentText else p.text3, label = "navfg")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Tab) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(item.icon, contentDescription = null, tint = fg, modifier = Modifier.size(23.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(item.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = fg, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Боковая стеклянная панель для планшета и раскрытого Fold.
 * [compact] — узкая «рельса» (иконка + подпись), чтобы списку и карточке хватило ширины.
 */
@Composable
fun GlassSidebar(
    items: List<NavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    header: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    val p = Glass.colors
    Column(
        modifier
            .width(if (compact) 84.dp else 232.dp)
            .fillMaxHeight()
            .glass(RoundedCornerShape(28.dp), GlassLevel.STRONG)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 4.dp),
        horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        header()
        items.forEachIndexed { i, item ->
            val active = i == selected
            val bg by animateColorAsState(if (active) p.accentSoft else Color.Transparent, label = "sbbg")
            val fg by animateColorAsState(if (active) p.accentText else p.text2, label = "sbfg")
            if (compact) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .pressable({ onSelect(i) }, scaleDown = 0.94f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = fg, modifier = Modifier.size(23.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(item.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = fg, maxLines = 1)
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressable({ onSelect(i) }, scaleDown = 0.97f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(bg)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(item.icon, contentDescription = null, tint = fg, modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(item.label, style = MaterialTheme.typography.titleSmall, color = fg, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        footer()
    }
}

// ───────────────────────── Знак Orbit ─────────────────────────

private val OrbitIce = listOf(Color(0xFFCFE8FF), Color(0xFF7CC4FF), Color(0xFF9C8CFF))

/**
 * Знак приложения: стеклянная сфера на наклонной орбите со спутником.
 * [satellite] — угол спутника на орбите в радианах (для анимации); по умолчанию — как на иконке.
 */
@Composable
fun OrbitMark(modifier: Modifier = Modifier, satellite: Float? = null) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        val ox = (size.width - 100f * s) / 2f
        val oy = (size.height - 100f * s) / 2f
        fun pt(x: Float, y: Float) = Offset(ox + x * s, oy + y * s)
        val ice = Brush.linearGradient(OrbitIce, start = pt(10f, 10f), end = pt(90f, 90f))
        val center = pt(50f, 52f)
        rotate(-18f, pivot = center) {
            drawOval(brush = ice, topLeft = pt(15f, 39f), size = Size(70f * s, 26f * s), style = Stroke(width = 3.4f * s))
            if (satellite != null) {
                val sx = 50f + 35f * kotlin.math.cos(satellite)
                val sy = 52f + 13f * kotlin.math.sin(satellite)
                drawCircle(Color(0xFFCFE8FF), radius = 5.5f * s, center = pt(sx, sy))
            }
        }
        drawCircle(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f)), startY = oy + 36f * s, endY = oy + 68f * s),
            radius = 16f * s,
            center = center,
        )
        drawCircle(brush = ice, radius = 16f * s, center = center, style = Stroke(width = 3.4f * s))
        drawArc(
            color = Color.White.copy(alpha = 0.75f),
            startAngle = 200f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = pt(39f, 41f),
            size = Size(22f * s, 22f * s),
            style = Stroke(width = 2.4f * s, cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
        if (satellite == null) drawCircle(Color(0xFFCFE8FF), radius = 5.5f * s, center = pt(81.9f, 39.1f))
    }
}
