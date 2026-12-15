package ai.victorious.notes.ui.notes

import ai.victorious.filemanager.core.notes.ForceDirectedLayout
import ai.victorious.filemanager.core.notes.GraphEdge
import ai.victorious.filemanager.core.notes.GraphNode
import ai.victorious.filemanager.core.notes.NoteGraph
import ai.victorious.filemanager.core.notes.Vault
import ai.victorious.filemanager.core.notes.Vec2
import ai.victorious.notes.ui.Dim
import ai.victorious.notes.ui.theme.Neon
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class GraphData(val nodes: List<GraphNode>, val edges: List<GraphEdge>, val pos: Map<String, Vec2>)

/** Whole-vault link graph. Layout comes from the shared ForceDirectedLayout (VictorFiles engine). */
@Composable
fun GraphView(vault: Vault, version: Int, onBack: () -> Unit, onOpen: (String) -> Unit) {
    var data by remember { mutableStateOf<GraphData?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val measurer = rememberTextMeasurer()

    LaunchedEffect(vault, version) {
        data = withContext(Dispatchers.Default) {
            val (nodes, edges) = NoteGraph.build(vault.index)
            val layout = ForceDirectedLayout(nodes.map { it.path }, edges.map { it.from to it.to })
            layout.step(iterations = if (nodes.size > 300) 60 else 200)
            GraphData(nodes, edges, layout.positions.toMap())
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Neon.Cyan) }
            Text("Graph", style = MaterialTheme.typography.titleLarge)
        }
        val d = data
        if (d == null) { Dim("Laying out notes…", Modifier.padding(16.dp)); return@Column }
        if (d.nodes.isEmpty()) { Dim("No notes yet.", Modifier.padding(16.dp)); return@Column }
        Dim("Pinch to zoom, drag to move, tap a dot to open the note.", Modifier.padding(horizontal = 16.dp))
        val minX = d.pos.values.minOf { it.x }; val maxX = d.pos.values.maxOf { it.x }
        val minY = d.pos.values.minOf { it.y }; val maxY = d.pos.values.maxOf { it.y }
        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(d) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(0.2f, 6f); offset += pan } }
                .pointerInput(d, scale, offset) {
                    detectTapGestures { tap ->
                        val fit = fitScale(size.width.toFloat(), size.height.toFloat(), maxX - minX, maxY - minY)
                        val hit = d.nodes.minByOrNull { n ->
                            val p = toScreen(d.pos.getValue(n.path), minX, minY, fit, scale, offset)
                            (p - tap).getDistance()
                        }
                        if (hit != null && (toScreen(d.pos.getValue(hit.path), minX, minY, fit, scale, offset) - tap).getDistance() < 48f) onOpen(hit.path)
                    }
                },
        ) {
            val fit = fitScale(size.width, size.height, maxX - minX, maxY - minY)
            d.edges.forEach { e ->
                val a = d.pos[e.from] ?: return@forEach; val b = d.pos[e.to] ?: return@forEach
                drawLine(Neon.Cyan.copy(alpha = 0.35f), toScreen(a, minX, minY, fit, scale, offset), toScreen(b, minX, minY, fit, scale, offset), strokeWidth = 2f)
            }
            val degree = d.edges.flatMap { listOf(it.from, it.to) }.groupingBy { it }.eachCount()
            d.nodes.forEach { n ->
                val p = toScreen(d.pos.getValue(n.path), minX, minY, fit, scale, offset)
                val r = 8f + 3f * (degree[n.path] ?: 0).coerceAtMost(8)
                drawCircle(Neon.Magenta.copy(alpha = 0.25f), r * 1.8f, p)
                drawCircle(Neon.Magenta, r, p)
                if (scale > 0.6f) drawText(measurer, n.title, p + Offset(r + 4f, -12f), TextStyle(color = Neon.Text, fontSize = 11.sp))
            }
        }
    }
}

private fun fitScale(w: Float, h: Float, spanX: Float, spanY: Float): Float =
    minOf((w - 120f) / spanX.coerceAtLeast(1f), (h - 120f) / spanY.coerceAtLeast(1f)).coerceIn(0.05f, 4f)

private fun toScreen(v: Vec2, minX: Float, minY: Float, fit: Float, scale: Float, offset: Offset): Offset =
    Offset((v.x - minX) * fit * scale + 60f + offset.x, (v.y - minY) * fit * scale + 60f + offset.y)
