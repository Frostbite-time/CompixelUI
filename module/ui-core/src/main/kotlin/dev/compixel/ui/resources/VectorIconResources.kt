package dev.compixel.ui.resources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import java.io.ByteArrayInputStream
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import kotlin.math.roundToInt
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.ErrorHandler
import org.xml.sax.InputSource
import org.xml.sax.SAXParseException

/**
 * A monochrome SVG vector icon decoded from a host resource pack, with precomputed foreground and vertical drop-shadow
 * vector [Path]s.
 *
 * Rectilinear pixel-art SVGs on an integer grid up to 64×64 (such as OreUI's 24×24 16×-tier icons) are decoded by
 * independently rasterizing and unioning each SVG shape element (preventing sibling `<path>` winding cancellations),
 * computing the exact exposed-underside AE2 vertical drop shadow, and tracing seamless outer/hole boundary contours.
 * Non-rectilinear or curved resource-pack SVGs fall back seamlessly to Compose's vector [PathParser].
 */
@Immutable
class VectorIcon
internal constructor(
    val viewWidth: Float,
    val viewHeight: Float,
    val foregroundPath: Path,
    /** Exposed-underside vertical drop shadow (`shiftDown(1..dy) \ fg`), safe beneath translucent foregrounds. */
    val shadowPath: Path,
    /**
     * Unioned vertical drop shadow (`shiftDown(1..dy)`), tucked beneath strokes ≥ 2 units tall so fractional scales
     * never show background seam bleed between an opaque foreground and its drop shadow.
     */
    internal val opaqueShadowPath: Path,
    val isPixelGrid: Boolean,
    val pixelGridWidth: Int,
    val pixelGridHeight: Int,
    val shadowDepth: Int,
    private val pixelCells: BooleanArray?,
    private val shadowCells: BooleanArray?,
) {
    /** Whether pixel cell `(x, y)` is filled. Only valid when [isPixelGrid] is `true`. */
    fun isPixelFilled(x: Int, y: Int): Boolean {
        val cells = checkNotNull(pixelCells) { "VectorIcon is not backed by a rectilinear pixel grid" }
        require(x in 0 until pixelGridWidth && y in 0 until pixelGridHeight) {
            "Cell ($x, $y) is outside ${pixelGridWidth}x${pixelGridHeight}"
        }
        return cells[y * pixelGridWidth + x]
    }

    /** Whether exposed drop-shadow cell `(x, y)` is filled. Only valid when [isPixelGrid] is `true`. */
    fun isShadowFilled(x: Int, y: Int): Boolean {
        val cells = checkNotNull(shadowCells) { "VectorIcon is not backed by a rectilinear pixel grid" }
        val shadowH = pixelGridHeight + shadowDepth
        require(x in 0 until pixelGridWidth && y in 0 until shadowH) {
            "Shadow cell ($x, $y) is outside ${pixelGridWidth}x$shadowH"
        }
        return cells[y * pixelGridWidth + x]
    }

    companion object {
        private const val MAX_PIXEL_GRID = 64
        private const val EPS = 1e-3f

        /** Decodes a monochrome SVG document into a [VectorIcon]. Throws on missing, malformed, or empty SVG input. */
        fun parseSvg(path: String, bytes: ByteArray): VectorIcon {
            require(bytes.isNotEmpty()) { "Empty SVG resource: $path" }
            val doc =
                try {
                    newSecureDocumentBuilder().parse(ByteArrayInputStream(bytes))
                } catch (e: Exception) {
                    throw IllegalArgumentException("Invalid SVG XML in $path: ${e.message}", e)
                }
            val root = doc.documentElement ?: throw IllegalArgumentException("Missing root element in $path")
            val rootTag = (root.localName ?: root.tagName).lowercase()
            require(rootTag == "svg") { "Expected <svg> root in $path, found <$rootTag>" }

            val viewBox = parseViewBox(root)
            require(
                viewBox.width > 0f && viewBox.height > 0f && viewBox.width.isFinite() && viewBox.height.isFinite()
            ) {
                "Invalid SVG viewBox/size in $path"
            }

            val collector = ShapeCollector()
            collector.collect(root, InheritedStyle())
            require(collector.shapes.isNotEmpty()) { "SVG has no drawable shapes: $path" }

            val gridW = viewBox.width.roundToInt()
            val gridH = viewBox.height.roundToInt()
            val canUsePixelGrid =
                !collector.hasUnsupportedTransform &&
                    abs(viewBox.width - gridW) < EPS &&
                    abs(viewBox.height - gridH) < EPS &&
                    gridW in 1..MAX_PIXEL_GRID &&
                    gridH in 1..MAX_PIXEL_GRID

            if (canUsePixelGrid) {
                val pixelCells = tryRasterizeRectilinear(collector.shapes, viewBox.minX, viewBox.minY, gridW, gridH)
                if (pixelCells != null && pixelCells.any { it }) {
                    val dy = (gridH / 12f).roundToInt().coerceAtLeast(1)
                    val shadowH = gridH + dy
                    val opaqueShadowCells = BooleanArray(gridW * shadowH)
                    val exposedShadowCells = BooleanArray(gridW * shadowH)
                    for (y in 0 until shadowH) {
                        for (x in 0 until gridW) {
                            var cast = false
                            for (step in 1..dy) {
                                val srcY = y - step
                                if (srcY in 0 until gridH && pixelCells[srcY * gridW + x]) {
                                    cast = true
                                    break
                                }
                            }
                            if (cast) {
                                opaqueShadowCells[y * gridW + x] = true
                                if (y >= gridH || !pixelCells[y * gridW + x]) {
                                    exposedShadowCells[y * gridW + x] = true
                                }
                            }
                        }
                    }
                    return VectorIcon(
                        viewWidth = gridW.toFloat(),
                        viewHeight = gridH.toFloat(),
                        foregroundPath = traceContoursToPath(pixelCells, gridW, gridH),
                        shadowPath = traceContoursToPath(exposedShadowCells, gridW, shadowH),
                        opaqueShadowPath = traceContoursToPath(opaqueShadowCells, gridW, shadowH),
                        isPixelGrid = true,
                        pixelGridWidth = gridW,
                        pixelGridHeight = gridH,
                        shadowDepth = dy,
                        pixelCells = pixelCells,
                        shadowCells = exposedShadowCells,
                    )
                }
            }

            return buildGeneralVectorIcon(path, collector.shapes, viewBox)
        }

        private data class ViewBox(val minX: Float, val minY: Float, val width: Float, val height: Float)

        private data class InheritedStyle(
            val fill: String = "black",
            val fillRule: String = "nonzero",
            val opacity: Float = 1f,
            val fillOpacity: Float = 1f,
            val hidden: Boolean = false,
            val tx: Float = 0f,
            val ty: Float = 0f,
        )

        private sealed interface RawShape {
            val fillRule: String
            val tx: Float
            val ty: Float

            data class PathData(
                val d: String,
                override val fillRule: String,
                override val tx: Float,
                override val ty: Float,
            ) : RawShape

            data class RectShape(
                val x: Float,
                val y: Float,
                val w: Float,
                val h: Float,
                override val fillRule: String,
                override val tx: Float,
                override val ty: Float,
            ) : RawShape
        }

        private class ShapeCollector {
            val shapes = ArrayList<RawShape>()
            var hasUnsupportedTransform = false

            fun collect(element: Element, parent: InheritedStyle) {
                val tag = (element.localName ?: element.tagName).lowercase()
                if (tag in SKIPPED_CONTAINERS) return

                val style = resolveStyle(element, parent)
                if (style.hidden || style.opacity <= 0f) return

                val transformAttr = element.getAttribute("transform").trim()
                val nextStyle =
                    if (transformAttr.isEmpty()) {
                        style
                    } else {
                        val translate = parseSimpleTranslate(transformAttr)
                        if (translate != null) {
                            style.copy(tx = style.tx + translate.first, ty = style.ty + translate.second)
                        } else {
                            hasUnsupportedTransform = true
                            style
                        }
                    }

                val isVisibleFill =
                    nextStyle.fillOpacity > 0f && nextStyle.fill != "none" && nextStyle.fill != "transparent"

                when (tag) {
                    "path" -> {
                        val d = element.getAttribute("d").trim()
                        if (isVisibleFill && d.isNotEmpty()) {
                            shapes += RawShape.PathData(d, nextStyle.fillRule, nextStyle.tx, nextStyle.ty)
                        }
                    }
                    "rect" -> {
                        if (isVisibleFill) {
                            val x = parseAttrFloat(element, "x", 0f)
                            val y = parseAttrFloat(element, "y", 0f)
                            val w = parseAttrFloat(element, "width", 0f)
                            val h = parseAttrFloat(element, "height", 0f)
                            val rx = parseAttrFloat(element, "rx", 0f)
                            val ry = parseAttrFloat(element, "ry", 0f)
                            if (w > 0f && h > 0f) {
                                if (rx > 0f || ry > 0f) {
                                    val rX = (if (rx > 0f) rx else ry).coerceAtMost(w * 0.5f)
                                    val rY = (if (ry > 0f) ry else rx).coerceAtMost(h * 0.5f)
                                    val d =
                                        "M${x + rX} $y H${x + w - rX} A$rX $rY 0 0 1 ${x + w} ${y + rY} " +
                                            "V${y + h - rY} A$rX $rY 0 0 1 ${x + w - rX} ${y + h} " +
                                            "H${x + rX} A$rX $rY 0 0 1 $x ${y + h - rY} " +
                                            "V${y + rY} A$rX $rY 0 0 1 ${x + rX} $y Z"
                                    shapes += RawShape.PathData(d, nextStyle.fillRule, nextStyle.tx, nextStyle.ty)
                                } else {
                                    shapes +=
                                        RawShape.RectShape(x, y, w, h, nextStyle.fillRule, nextStyle.tx, nextStyle.ty)
                                }
                            }
                        }
                    }
                    "polygon",
                    "polyline" -> {
                        if (isVisibleFill) {
                            val nums = parseNumberList(element.getAttribute("points"))
                            if (nums.size >= 6) {
                                val sb = StringBuilder()
                                sb.append('M').append(nums[0]).append(' ').append(nums[1])
                                var idx = 2
                                while (idx + 1 < nums.size) {
                                    sb.append('L').append(nums[idx]).append(' ').append(nums[idx + 1])
                                    idx += 2
                                }
                                sb.append('Z')
                                shapes +=
                                    RawShape.PathData(sb.toString(), nextStyle.fillRule, nextStyle.tx, nextStyle.ty)
                            }
                        }
                    }
                    "circle" -> {
                        if (isVisibleFill) {
                            val cx = parseAttrFloat(element, "cx", 0f)
                            val cy = parseAttrFloat(element, "cy", 0f)
                            val r = parseAttrFloat(element, "r", 0f)
                            if (r > 0f) {
                                val d = "M${cx - r} $cy A$r $r 0 1 0 ${cx + r} $cy A$r $r 0 1 0 ${cx - r} $cy Z"
                                shapes += RawShape.PathData(d, nextStyle.fillRule, nextStyle.tx, nextStyle.ty)
                            }
                        }
                    }
                    "ellipse" -> {
                        if (isVisibleFill) {
                            val cx = parseAttrFloat(element, "cx", 0f)
                            val cy = parseAttrFloat(element, "cy", 0f)
                            val rx = parseAttrFloat(element, "rx", 0f)
                            val ry = parseAttrFloat(element, "ry", 0f)
                            if (rx > 0f && ry > 0f) {
                                val d = "M${cx - rx} $cy A$rx $ry 0 1 0 ${cx + rx} $cy A$rx $ry 0 1 0 ${cx - rx} $cy Z"
                                shapes += RawShape.PathData(d, nextStyle.fillRule, nextStyle.tx, nextStyle.ty)
                            }
                        }
                    }
                    else -> {
                        val children = element.childNodes
                        for (i in 0 until children.length) {
                            val node = children.item(i)
                            if (node.nodeType == Node.ELEMENT_NODE) {
                                collect(node as Element, nextStyle)
                            }
                        }
                    }
                }
            }
        }

        private val SKIPPED_CONTAINERS =
            setOf(
                "defs",
                "clippath",
                "mask",
                "symbol",
                "style",
                "title",
                "desc",
                "metadata",
                "lineargradient",
                "radialgradient",
                "pattern",
                "filter",
            )

        private fun newSecureDocumentBuilder() =
            DocumentBuilderFactory.newInstance()
                .apply {
                    isNamespaceAware = true
                    isValidating = false
                    setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
                    runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                    runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                    runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
                    isXIncludeAware = false
                    isExpandEntityReferences = false
                }
                .newDocumentBuilder()
                .apply {
                    setEntityResolver { _, _ -> InputSource(StringReader("")) }
                    setErrorHandler(
                        object : ErrorHandler {
                            override fun warning(exception: SAXParseException) = Unit

                            override fun error(exception: SAXParseException) {
                                throw exception
                            }

                            override fun fatalError(exception: SAXParseException) {
                                throw exception
                            }
                        }
                    )
                }

        private fun parseViewBox(root: Element): ViewBox {
            val vb = root.getAttribute("viewBox").trim()
            if (vb.isNotEmpty()) {
                val nums = parseNumberList(vb)
                if (nums.size == 4) {
                    return ViewBox(nums[0], nums[1], nums[2], nums[3])
                }
            }
            val w = parseLengthAttr(root.getAttribute("width")) ?: 24f
            val h = parseLengthAttr(root.getAttribute("height")) ?: 24f
            return ViewBox(0f, 0f, w, h)
        }

        private fun parseLengthAttr(raw: String): Float? {
            val cleaned = raw.trim().removeSuffix("px").trim()
            return cleaned.toFloatOrNull()
        }

        private fun parseAttrFloat(element: Element, name: String, default: Float): Float =
            parseLengthAttr(element.getAttribute(name)) ?: default

        private fun resolveStyle(element: Element, parent: InheritedStyle): InheritedStyle {
            var fill = parent.fill
            var fillRule = parent.fillRule
            var opacity = parent.opacity
            var fillOpacity = parent.fillOpacity
            var hidden = parent.hidden

            fun applyProp(key: String, value: String) {
                val v = value.trim().lowercase()
                if (v.isEmpty()) return
                when (key) {
                    "fill" -> fill = v
                    "fill-rule" -> fillRule = v
                    "opacity" -> v.toFloatOrNull()?.let { opacity *= it.coerceIn(0f, 1f) }
                    "fill-opacity" -> v.toFloatOrNull()?.let { fillOpacity *= it.coerceIn(0f, 1f) }
                    "display" -> if (v == "none") hidden = true
                    "visibility" -> if (v == "hidden" || v == "collapse") hidden = true
                }
            }

            for (attr in listOf("fill", "fill-rule", "opacity", "fill-opacity", "display", "visibility")) {
                if (element.hasAttribute(attr)) applyProp(attr, element.getAttribute(attr))
            }
            val inlineStyle = element.getAttribute("style")
            if (inlineStyle.isNotEmpty()) {
                for (decl in inlineStyle.split(';')) {
                    val colon = decl.indexOf(':')
                    if (colon > 0) {
                        applyProp(decl.substring(0, colon).trim().lowercase(), decl.substring(colon + 1))
                    }
                }
            }
            return parent.copy(
                fill = fill,
                fillRule = fillRule,
                opacity = opacity,
                fillOpacity = fillOpacity,
                hidden = hidden,
            )
        }

        private val TRANSLATE_REGEX = Regex("""^translate\(\s*([^,\s)]+)(?:[\s,]+([^)\s]+))?\s*\)$""")

        private fun parseSimpleTranslate(transform: String): Pair<Float, Float>? {
            val match = TRANSLATE_REGEX.matchEntire(transform) ?: return null
            val tx = match.groupValues[1].toFloatOrNull() ?: return null
            val ty = match.groupValues[2].takeIf { it.isNotEmpty() }?.toFloatOrNull() ?: 0f
            return tx to ty
        }

        private val NUMBER_REGEX = Regex("""[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?""")

        private fun parseNumberList(raw: String): FloatArray {
            if (raw.isBlank()) return FloatArray(0)
            val list = ArrayList<Float>()
            for (match in NUMBER_REGEX.findAll(raw)) {
                match.value.toFloatOrNull()?.let { list += it }
            }
            return list.toFloatArray()
        }

        private data class VerticalEdge(val x: Float, val y1: Float, val y2: Float)

        /**
         * Attempts to rasterize all shapes onto an exact `gridW × gridH` boolean grid if every shape is strictly
         * axis-aligned on integer coordinates. Returns `null` if any shape uses curves, diagonals, or fractional
         * vertices so the caller falls back to the general vector [PathParser] pipeline.
         */
        private fun tryRasterizeRectilinear(
            shapes: List<RawShape>,
            minX: Float,
            minY: Float,
            gridW: Int,
            gridH: Int,
        ): BooleanArray? {
            val unionGrid = BooleanArray(gridW * gridH)
            for (shape in shapes) {
                when (shape) {
                    is RawShape.RectShape -> {
                        val x1f = shape.x + shape.tx - minX
                        val y1f = shape.y + shape.ty - minY
                        val x2f = x1f + shape.w
                        val y2f = y1f + shape.h
                        if (!isNearInt(x1f) || !isNearInt(y1f) || !isNearInt(x2f) || !isNearInt(y2f)) return null
                        val x1 = x1f.roundToInt().coerceIn(0, gridW)
                        val y1 = y1f.roundToInt().coerceIn(0, gridH)
                        val x2 = x2f.roundToInt().coerceIn(0, gridW)
                        val y2 = y2f.roundToInt().coerceIn(0, gridH)
                        for (py in y1 until y2) {
                            for (px in x1 until x2) {
                                unionGrid[py * gridW + px] = true
                            }
                        }
                    }
                    is RawShape.PathData -> {
                        val subpaths =
                            parseRectilinearSubpaths(shape.d, shape.tx - minX, shape.ty - minY) ?: return null
                        val edges = ArrayList<VerticalEdge>()
                        for (poly in subpaths) {
                            val n = poly.size / 2
                            if (n < 3) continue
                            for (k in 0 until n) {
                                val x1 = poly[k * 2]
                                val y1 = poly[k * 2 + 1]
                                val next = (k + 1) % n
                                val x2 = poly[next * 2]
                                val y2 = poly[next * 2 + 1]
                                val dx = abs(x2 - x1)
                                val dy = abs(y2 - y1)
                                if (dx > EPS && dy > EPS) return null // diagonal -> general vector path
                                if (dy > EPS) {
                                    edges += VerticalEdge(x1, y1, y2)
                                }
                            }
                        }
                        if (edges.isEmpty()) continue
                        val evenOdd = shape.fillRule == "evenodd"
                        // Rasterize this <path> independently and OR-union into unionGrid!
                        for (py in 0 until gridH) {
                            val sy = py + 0.5f
                            for (px in 0 until gridW) {
                                if (unionGrid[py * gridW + px]) continue
                                val sx = px + 0.5f
                                var winding = 0
                                for (i in edges.indices) {
                                    val e = edges[i]
                                    if (e.x > sx) {
                                        if (e.y1 <= sy && sy < e.y2) {
                                            winding++
                                        } else if (e.y2 <= sy && sy < e.y1) {
                                            winding--
                                        }
                                    }
                                }
                                val inside = if (evenOdd) (winding and 1) != 0 else winding != 0
                                if (inside) unionGrid[py * gridW + px] = true
                            }
                        }
                    }
                }
            }
            return unionGrid
        }

        private val PATH_TOKEN_REGEX = Regex("""[A-Za-z]|[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?""")

        private fun parseRectilinearSubpaths(d: String, offsetX: Float, offsetY: Float): List<FloatArray>? {
            val tokens = PATH_TOKEN_REGEX.findAll(d).map { it.value }.toList()
            val subpaths = ArrayList<FloatArray>()
            val pts = ArrayList<Float>()
            var i = 0
            var cmd = '\u0000'
            var cx = 0f
            var cy = 0f
            var sx = 0f
            var sy = 0f

            fun flush() {
                if (pts.isNotEmpty()) {
                    subpaths += pts.toFloatArray()
                    pts.clear()
                }
            }

            fun appendPoint(x: Float, y: Float): Boolean {
                val gx = x + offsetX
                val gy = y + offsetY
                if (!isNearInt(gx) || !isNearInt(gy)) return false
                pts += gx.roundToInt().toFloat()
                pts += gy.roundToInt().toFloat()
                return true
            }

            while (i < tokens.size) {
                val tok = tokens[i]
                if (tok.length == 1 && tok[0].isLetter()) {
                    cmd = tok[0]
                    i++
                    if (cmd == 'Z' || cmd == 'z') {
                        flush()
                        cx = sx
                        cy = sy
                    } else if (cmd !in "MmLlHhVv") {
                        return null // curve / arc command -> general vector path
                    }
                    continue
                }
                when (cmd) {
                    'M' -> {
                        if (i + 1 >= tokens.size) return null
                        flush()
                        cx = tokens[i].toFloatOrNull() ?: return null
                        cy = tokens[i + 1].toFloatOrNull() ?: return null
                        sx = cx
                        sy = cy
                        if (!appendPoint(cx, cy)) return null
                        i += 2
                        cmd = 'L'
                    }
                    'm' -> {
                        if (i + 1 >= tokens.size) return null
                        flush()
                        cx += tokens[i].toFloatOrNull() ?: return null
                        cy += tokens[i + 1].toFloatOrNull() ?: return null
                        sx = cx
                        sy = cy
                        if (!appendPoint(cx, cy)) return null
                        i += 2
                        cmd = 'l'
                    }
                    'L' -> {
                        if (i + 1 >= tokens.size) return null
                        cx = tokens[i].toFloatOrNull() ?: return null
                        cy = tokens[i + 1].toFloatOrNull() ?: return null
                        if (!appendPoint(cx, cy)) return null
                        i += 2
                    }
                    'l' -> {
                        if (i + 1 >= tokens.size) return null
                        cx += tokens[i].toFloatOrNull() ?: return null
                        cy += tokens[i + 1].toFloatOrNull() ?: return null
                        if (!appendPoint(cx, cy)) return null
                        i += 2
                    }
                    'H' -> {
                        cx = tokens[i].toFloatOrNull() ?: return null
                        if (!appendPoint(cx, cy)) return null
                        i += 1
                    }
                    'h' -> {
                        cx += tokens[i].toFloatOrNull() ?: return null
                        if (!appendPoint(cx, cy)) return null
                        i += 1
                    }
                    'V' -> {
                        cy = tokens[i].toFloatOrNull() ?: return null
                        if (!appendPoint(cx, cy)) return null
                        i += 1
                    }
                    'v' -> {
                        cy += tokens[i].toFloatOrNull() ?: return null
                        if (!appendPoint(cx, cy)) return null
                        i += 1
                    }
                    else -> return null
                }
            }
            flush()
            return subpaths
        }

        private fun isNearInt(value: Float): Boolean = abs(value - value.roundToInt()) < EPS

        /**
         * Traces seamless outer (CW) and hole (CCW) rectilinear polygon contours from a binary grid so the resulting
         * [Path] has zero internal shared edges and renders artifact-free at arbitrary non-integer scales.
         */
        private fun traceContoursToPath(cells: BooleanArray, width: Int, height: Int): Path {
            val stride = width + 1
            val outMask = ByteArray(stride * (height + 1))

            fun filled(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height && cells[y * width + x]

            fun addEdge(vx: Int, vy: Int, dir: Int) {
                val idx = vy * stride + vx
                outMask[idx] = (outMask[idx].toInt() or (1 shl dir)).toByte()
            }

            // Directions in Y-down screen space: 0=Right(+x), 1=Down(+y), 2=Left(-x), 3=Up(-y)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    if (!cells[y * width + x]) continue
                    if (!filled(x, y - 1)) addEdge(x, y, 0) // top edge -> right
                    if (!filled(x + 1, y)) addEdge(x + 1, y, 1) // right edge -> down
                    if (!filled(x, y + 1)) addEdge(x + 1, y + 1, 2) // bottom edge -> left
                    if (!filled(x - 1, y)) addEdge(x, y + 1, 3) // left edge -> up
                }
            }

            val dx = intArrayOf(1, 0, -1, 0)
            val dy = intArrayOf(0, 1, 0, -1)
            val path = Path().apply { fillType = PathFillType.NonZero }
            val polyX = ArrayList<Int>()
            val polyY = ArrayList<Int>()

            for (startY in 0..height) {
                for (startX in 0..width) {
                    val startIdx = startY * stride + startX
                    while (outMask[startIdx].toInt() != 0) {
                        var mask = outMask[startIdx].toInt()
                        var dir = 0
                        while (dir < 4 && (mask and (1 shl dir)) == 0) dir++
                        outMask[startIdx] = (mask and (1 shl dir).inv()).toByte()

                        polyX.clear()
                        polyY.clear()
                        polyX += startX
                        polyY += startY

                        var vx = startX + dx[dir]
                        var vy = startY + dy[dir]
                        var prevDir = dir
                        val firstDir = dir

                        while (vx != startX || vy != startY) {
                            val idx = vy * stride + vx
                            mask = outMask[idx].toInt()
                            // Prefer right-turn at diagonal touches so loops stay simple non-self-intersecting contours
                            val rightDir = (prevDir + 1) and 3
                            val straightDir = prevDir
                            val leftDir = (prevDir + 3) and 3
                            val nextDir =
                                when {
                                    (mask and (1 shl rightDir)) != 0 -> rightDir
                                    (mask and (1 shl straightDir)) != 0 -> straightDir
                                    (mask and (1 shl leftDir)) != 0 -> leftDir
                                    else -> error("Open contour at ($vx, $vy)")
                                }
                            outMask[idx] = (mask and (1 shl nextDir).inv()).toByte()
                            if (nextDir != prevDir) {
                                polyX += vx
                                polyY += vy
                            }
                            vx += dx[nextDir]
                            vy += dy[nextDir]
                            prevDir = nextDir
                        }

                        // If loop closed collinearly with first segment, drop redundant start vertex
                        val startOffset = if (prevDir == firstDir && polyX.size > 2) 1 else 0
                        path.moveTo(polyX[startOffset].toFloat(), polyY[startOffset].toFloat())
                        for (k in (startOffset + 1) until polyX.size) {
                            path.lineTo(polyX[k].toFloat(), polyY[k].toFloat())
                        }
                        path.close()
                    }
                }
            }
            return path
        }

        private fun buildGeneralVectorIcon(path: String, shapes: List<RawShape>, viewBox: ViewBox): VectorIcon {
            var foreground: Path? = null
            for (shape in shapes) {
                val d =
                    when (shape) {
                        is RawShape.PathData -> shape.d
                        is RawShape.RectShape -> "M${shape.x} ${shape.y}h${shape.w}v${shape.h}h${-shape.w}z"
                    }
                val parsed =
                    try {
                        PathParser().parsePathString(d).toPath()
                    } catch (e: Exception) {
                        throw IllegalArgumentException("Invalid SVG path in $path: ${e.message}", e)
                    }
                parsed.fillType = if (shape.fillRule == "evenodd") PathFillType.EvenOdd else PathFillType.NonZero
                val ox = shape.tx - viewBox.minX
                val oy = shape.ty - viewBox.minY
                if (ox != 0f || oy != 0f) parsed.translate(Offset(ox, oy))
                foreground =
                    if (foreground == null) {
                        parsed
                    } else {
                        Path.combine(PathOperation.Union, foreground, parsed)
                    }
            }
            val fg = requireNotNull(foreground) { "SVG produced empty geometry: $path" }
            require(!fg.isEmpty) { "SVG produced empty geometry: $path" }

            val dy = viewBox.height / 12f
            val halfDrop = Path().apply { addPath(fg, Offset(0f, dy * 0.5f)) }
            val fullDrop = Path().apply { addPath(fg, Offset(0f, dy)) }
            val opaqueShadow = Path.combine(PathOperation.Union, halfDrop, fullDrop)
            val exposedShadow = Path.combine(PathOperation.Difference, opaqueShadow, fg)
            return VectorIcon(
                viewWidth = viewBox.width,
                viewHeight = viewBox.height,
                foregroundPath = fg,
                shadowPath = exposedShadow,
                opaqueShadowPath = opaqueShadow,
                isPixelGrid = false,
                pixelGridWidth = 0,
                pixelGridHeight = 0,
                shadowDepth = 0,
                pixelCells = null,
                shadowCells = null,
            )
        }
    }
}

private object VectorIconResource : ResourceType<VectorIcon> {
    override fun decode(path: String, bytes: ByteArray): VectorIcon = VectorIcon.parseSvg(path, bytes)
}

/**
 * A monochrome SVG vector icon from the host's active resource packs (e.g. `compixel:icons/16/save.svg`). Resource
 * packs can replace the file and reloads update existing icons in place. Missing or invalid SVGs, and hosts without
 * resources, return [fallback].
 */
@Composable
fun vectorIconResource(path: String, fallback: VectorIcon): VectorIcon =
    LocalResources.current?.load(path, VectorIconResource)?.getOrDefault(fallback) ?: fallback

/**
 * Loads an optional SVG vector icon from the host's active resource packs, returning `null` if unavailable or invalid.
 */
@Composable
fun vectorIconResource(path: String): VectorIcon? = LocalResources.current?.load(path, VectorIconResource)?.getOrNull()

/**
 * Draws [icon] as crisp pixel-aligned vectors centered in the [DrawScope]'s bounds.
 *
 * At integer multiples of the icon's pixel grid (`12dp @ 1×/2×/3×/4×` on `24×24`), vertices land on exact device pixels
 * for razor-sharp edges; at non-integer scales (e.g. `1.5×`), Skia renders the unified contour [Path] with uniform
 * symmetric stroke weights instead of bitmap blur or lopsided nearest-neighbor collapse.
 */
fun DrawScope.drawVectorIcon(icon: VectorIcon, color: Color, shadowColor: Color? = null) {
    if (icon.viewWidth <= 0f || icon.viewHeight <= 0f || size.width <= 0f || size.height <= 0f) return
    val scale = minOf(size.width / icon.viewWidth, size.height / icon.viewHeight)
    val drawnWidth = icon.viewWidth * scale
    val drawnHeight = icon.viewHeight * scale
    val ox = ((size.width - drawnWidth) * 0.5f).roundToInt().toFloat()
    val oy = ((size.height - drawnHeight) * 0.5f).roundToInt().toFloat()
    withTransform({
        translate(left = ox, top = oy)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        if (shadowColor != null && shadowColor.alpha > 0f) {
            val shadow = if (color.alpha >= 0.99f) icon.opaqueShadowPath else icon.shadowPath
            drawPath(path = shadow, color = shadowColor)
        }
        drawPath(path = icon.foregroundPath, color = color)
    }
}
