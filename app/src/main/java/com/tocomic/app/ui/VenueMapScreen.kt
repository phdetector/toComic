package com.tocomic.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tocomic.app.R
import com.tocomic.app.data.CustomVenue
import com.tocomic.app.data.GateKind
import com.tocomic.app.data.VenueMapData
import com.tocomic.app.data.VenueMapRules
import com.tocomic.app.data.VenueMapState
import com.tocomic.app.model.Hall

/** 1:1 画布上的相对矩形（0..1）。 */
private data class RelRect(val x: Float, val y: Float, val w: Float, val h: Float)

// 四叶草示意图：西北 3.1/4.1，东北 2.1/1.1，西南 5.1/6.1，东南 7号馆/8.1（参照 CPSP 参考图的相对方位）。
private val VENUE_RECTS: Map<String, RelRect> = mapOf(
    "h3" to RelRect(0.085f, 0.155f, 0.33f, 0.115f),
    "h4" to RelRect(0.085f, 0.285f, 0.33f, 0.115f),
    "h2" to RelRect(0.585f, 0.155f, 0.33f, 0.115f),
    "h1" to RelRect(0.585f, 0.285f, 0.33f, 0.115f),
    "h5" to RelRect(0.085f, 0.605f, 0.33f, 0.115f),
    "h6" to RelRect(0.085f, 0.735f, 0.33f, 0.115f),
    "h7" to RelRect(0.585f, 0.605f, 0.33f, 0.115f),
    "h8" to RelRect(0.585f, 0.735f, 0.33f, 0.115f)
)

private val CLUSTER_RECTS: List<RelRect> = listOf(
    RelRect(0.055f, 0.135f, 0.39f, 0.285f),
    RelRect(0.555f, 0.135f, 0.39f, 0.285f),
    RelRect(0.055f, 0.585f, 0.39f, 0.285f),
    RelRect(0.555f, 0.585f, 0.39f, 0.285f)
)

/**
 * 场馆地图页。
 * - 底图是 CPSP 场馆图的示意重绘（不是 CP33 的图），顶部有说明。
 * - 场馆名可改、可加自定义场馆；出入口由用户自己选，默认未设置。
 * - 主界面当前所选展馆与某个场馆同名时，那块上画一个小圆点。
 */
@Composable
fun VenueMapScreen(
    state: VenueMapState,
    currentHall: Hall?,
    onBack: () -> Unit,
    onChange: (VenueMapState) -> Unit
) {
    var editingVenueId by remember { mutableStateOf<String?>(null) }
    var editingCustomId by remember { mutableStateOf<String?>(null) }
    var gatePickerKind by remember { mutableStateOf<GateKind?>(null) }

    val hallId = currentHall?.id.orEmpty()
    val hallTitle = currentHall?.title.orEmpty()
    val matchedSlots = remember(state.labels, hallId, hallTitle) {
        if (currentHall == null) emptySet()
        else VenueMapData.slots
            .filter { VenueMapRules.venueMatchesHall(VenueMapRules.labelOf(state, it), hallId, hallTitle) }
            .map { it.id }
            .toSet()
    }
    val matchedCustom = remember(state.customVenues, hallId, hallTitle) {
        if (currentHall == null) emptySet()
        else state.customVenues
            .filter { VenueMapRules.venueMatchesHall(it.label, hallId, hallTitle) }
            .map { it.id }
            .toSet()
    }

    BackHandler(onBack = onBack)

    val colors = MaterialTheme.colorScheme
    val hallDisplay = currentHall?.let { listOf(it.id, it.title).filter(String::isNotBlank).joinToString(" ") }
    val legendText = when {
        currentHall == null -> "主界面当前未选定单个展馆（全部展馆），地图上不显示小圆点。"
        matchedSlots.isEmpty() && matchedCustom.isEmpty() ->
            "当前展馆「$hallDisplay」在地图里没有同名场馆；可以点场馆改名，或添加自定义场馆。"
        else -> "● 小圆点 = 当前位置：$hallDisplay"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "返回")
                }
                Text(
                    text = VenueMapData.TITLE,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Text(
                        text = "CPSP 示意 · 非 CP33",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            // 说明：这是 CPSP 的场馆图，不是现在准备的 CP33
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "说明", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = VenueMapData.DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            // 出入口：只由用户自己选，默认未设置
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GateChip(
                    label = "入口",
                    value = VenueMapData.gateById(state.entryGate)?.label,
                    kind = GateKind.Entry,
                    modifier = Modifier.weight(1f)
                ) { gatePickerKind = GateKind.Entry }
                GateChip(
                    label = "出口",
                    value = VenueMapData.gateById(state.exitGate)?.label,
                    kind = GateKind.Exit,
                    modifier = Modifier.weight(1f)
                ) { gatePickerKind = GateKind.Exit }
            }

            MapCard(
                state = state,
                matchedSlots = matchedSlots,
                onVenueClick = { editingVenueId = it }
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (matchedSlots.isEmpty() && matchedCustom.isEmpty()) colors.surfaceVariant.copy(alpha = 0.5f) else colors.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = legendText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (matchedSlots.isEmpty() && matchedCustom.isEmpty()) colors.onSurfaceVariant else colors.onSurface
                )
            }

            OutlinedButton(
                onClick = {
                    val next = VenueMapRules.addCustomVenue(state)
                    if (next !== state) {
                        onChange(next)
                        editingCustomId = next.customVenues.lastOrNull()?.id
                    }
                },
                enabled = state.customVenues.size < VenueMapRules.MAX_CUSTOM_VENUES,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("添加场馆")
            }

            if (state.customVenues.isNotEmpty()) {
                CustomVenueGrid(
                    venues = state.customVenues,
                    matchedCustom = matchedCustom,
                    onClick = { editingCustomId = it }
                )
            }
            Text(
                text = "点场馆块可以改名；「添加场馆」可以加二楼、1.1 之类的自定义场馆。",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    val picking = gatePickerKind
    if (picking != null) {
        GatePickerSheet(
            kind = picking,
            selectedId = if (picking == GateKind.Entry) state.entryGate else state.exitGate,
            onPick = { gateId ->
                val next = if (picking == GateKind.Entry) VenueMapRules.setEntryGate(state, gateId)
                else VenueMapRules.setExitGate(state, gateId)
                onChange(next)
                gatePickerKind = null
            },
            onDismiss = { gatePickerKind = null }
        )
    }

    val editingSlot = editingVenueId?.let(VenueMapRules::slotById)
    if (editingSlot != null) {
        VenueEditSheet(
            title = "编辑场馆",
            initial = VenueMapRules.labelOf(state, editingSlot),
            allowReset = state.labels.containsKey(editingSlot.id),
            onDismiss = { editingVenueId = null },
            onSave = { text ->
                onChange(VenueMapRules.renameVenue(state, editingSlot.id, text))
                editingVenueId = null
            },
            onReset = {
                onChange(VenueMapRules.resetVenue(state, editingSlot.id))
                editingVenueId = null
            }
        )
    }

    val editingCustom = editingCustomId?.let { id -> state.customVenues.firstOrNull { it.id == id } }
    if (editingCustom != null) {
        VenueEditSheet(
            title = "编辑自定义场馆",
            initial = editingCustom.label,
            allowReset = false,
            onDismiss = { editingCustomId = null },
            onSave = { text ->
                if (text.isNotBlank()) onChange(VenueMapRules.renameCustomVenue(state, editingCustom.id, text))
                editingCustomId = null
            },
            onReset = null,
            onDelete = {
                onChange(VenueMapRules.removeCustomVenue(state, editingCustom.id))
                editingCustomId = null
            }
        )
    }
}

@Composable
private fun GateChip(
    label: String,
    value: String?,
    kind: GateKind,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (kind == GateKind.Entry) colors.primary else colors.tertiary
    val active = value != null
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.14f) else colors.surface,
        border = BorderStroke(1.dp, if (active) accent else colors.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(
                text = value ?: "未设置 · 点此选择",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) accent else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PersonDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun MapCard(
    state: VenueMapState,
    matchedSlots: Set<String>,
    onVenueClick: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(2.dp)
        ) {
            val boxW = maxWidth
            val boxH = maxHeight

            // 底：北广场、四个簇、中央广场、出入口标记
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // 北广场
                drawRoundRect(
                    color = colors.surfaceVariant,
                    topLeft = Offset(w * 0.30f, h * 0.012f),
                    size = Size(w * 0.40f, h * 0.05f),
                    cornerRadius = CornerRadius(w * 0.025f)
                )
                // 四个簇的底色
                CLUSTER_RECTS.forEach { r ->
                    drawRoundRect(
                        color = colors.surfaceVariant.copy(alpha = 0.5f),
                        topLeft = Offset(w * r.x, h * r.y),
                        size = Size(w * r.w, h * r.h),
                        cornerRadius = CornerRadius(w * 0.045f)
                    )
                }
                // 中央广场
                val center = Offset(w * 0.5f, h * 0.5f)
                drawCircle(color = colors.surfaceVariant.copy(alpha = 0.55f), radius = w * 0.105f, center = center)
                drawCircle(color = colors.outlineVariant, radius = w * 0.105f, center = center, style = Stroke(width = 1.dp.toPx()))
                // 出入口小圆标记
                VenueMapData.gates.forEach { gate ->
                    val selected = gate.id == state.entryGate || gate.id == state.exitGate
                    val gateColor = if (gate.kind == GateKind.Entry) colors.primary else colors.tertiary
                    val c = Offset(w * gate.fx, h * gate.fy)
                    val radius = w * 0.024f
                    if (selected) {
                        drawCircle(color = gateColor.copy(alpha = 0.22f), radius = radius * 1.6f, center = c)
                        drawCircle(color = gateColor, radius = radius, center = c)
                    } else {
                        drawCircle(color = colors.surface, radius = radius, center = c)
                        drawCircle(color = gateColor.copy(alpha = 0.55f), radius = radius, center = c, style = Stroke(width = 1.dp.toPx()))
                    }
                }
            }

            // 北广场文字
            Box(
                modifier = Modifier
                    .offset(x = boxW * 0.30f, y = boxH * 0.012f)
                    .size(boxW * 0.40f, boxH * 0.05f),
                contentAlignment = Alignment.Center
            ) {
                Text("北广场", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            Box(
                modifier = Modifier
                    .offset(x = boxW * 0.5f - 44.dp, y = boxH * 0.5f - 10.dp)
                    .width(88.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("中央广场", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }

            // 门口上的「入 / 出」字
            VenueMapData.gates.forEach { gate ->
                val selected = gate.id == state.entryGate || gate.id == state.exitGate
                val gateColor = if (gate.kind == GateKind.Entry) colors.primary else colors.tertiary
                val d = boxW * 0.048f
                Box(
                    modifier = Modifier
                        .offset(x = boxW * gate.fx - d * 0.5f, y = boxH * gate.fy - d * 0.5f)
                        .size(d),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (gate.kind == GateKind.Entry) "入" else "出",
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else gateColor
                    )
                }
            }

            // 八个场馆块（可点，改名 / 显示小圆点）
            VenueMapData.slots.forEach { slot ->
                val rect = VENUE_RECTS[slot.id] ?: return@forEach
                val matched = slot.id in matchedSlots
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .offset(x = boxW * rect.x, y = boxH * rect.y)
                        .size(boxW * rect.w, boxH * rect.h)
                        .clip(shape)
                        .background(colors.surface)
                        .border(
                            width = if (matched) 1.5.dp else 1.dp,
                            color = if (matched) colors.primary else colors.outlineVariant,
                            shape = shape
                        )
                        .clickable { onVenueClick(slot.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = VenueMapRules.labelOf(state, slot),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, lineHeight = 14.sp),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    if (matched) {
                        PersonDot(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomVenueGrid(
    venues: List<CustomVenue>,
    matchedCustom: Set<String>,
    onClick: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "自定义场馆",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        venues.chunked(2).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { venue ->
                    val matched = venue.id in matchedCustom
                    val shape = RoundedCornerShape(10.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(shape)
                            .clickable { onClick(venue.id) },
                        shape = shape,
                        color = colors.surface,
                        border = BorderStroke(
                            if (matched) 1.5.dp else 1.dp,
                            if (matched) colors.primary else colors.outlineVariant
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = venue.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            if (matched) {
                                PersonDot(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
                            }
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GatePickerSheet(
    kind: GateKind,
    selectedId: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (kind == GateKind.Entry) "选入口" else "选出口",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "只是在地图上标出你打算走的门；应用不替你预设走哪个，随时可以改或清除。",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            VenueMapData.gatesOf(kind).forEach { gate ->
                val selected = gate.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(gate.id) }
                        .background(if (selected) colors.primary.copy(alpha = 0.14f) else Color.Transparent)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = gate.label,
                        modifier = Modifier.weight(1f),
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (selected) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = "已选", tint = colors.primary)
                    }
                }
            }
            if (selectedId != null) {
                TextButton(onClick = { onPick(null) }, modifier = Modifier.align(Alignment.End)) {
                    Text("清除设置")
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("关闭")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VenueEditSheet(
    title: String,
    initial: String,
    allowReset: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onReset: (() -> Unit)?,
    onDelete: (() -> Unit)? = null
) {
    var text by remember(initial) { mutableStateOf(initial) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = text,
                onValueChange = { text = VenueMapRules.sanitizeLabel(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("场馆名称") }
            )
            Text(
                text = "改成你现场看到的名字，比如「一号馆」「2.1」；主界面选中的展馆和它同名时，地图上会显示小圆点。",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除场馆", color = FavoriteRed)
                    }
                }
                if (onReset != null && allowReset) {
                    TextButton(onClick = onReset) { Text("恢复默认") }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("取消") }
                TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) {
                    Text("保存", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
