package observable.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.ContainerObjectSelectionList
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.narration.NarratableEntry
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.level.ChunkPos
import observable.Observable
import observable.server.ProfilingData
import kotlin.math.roundToInt

class ReportScreen : Screen(Component.translatable("screen.observable.report")) {
    enum class Tab {
        INDIVIDUAL,
        CHUNKS,
        AGGREGATE,
        TRACES,
        INFO,
    }

    private var tab = Tab.INDIVIDUAL
    private var search = ""
    private var list: ReportList? = null
    private val tabButtons = mutableMapOf<Tab, Button>()

    override fun isPauseScreen() = false

    override fun init() {
        super.init()
        tabButtons.clear()

        val tabs = Tab.entries
        val gap = 4
        val tabW = ((width - 20) - gap * (tabs.size - 1)) / tabs.size
        tabs.forEachIndexed { i, t ->
            val btn =
                Button.builder(Component.translatable("text.observable.tab.${t.name.lowercase()}")) {
                    tab = t
                    refreshTabs()
                    rebuildList()
                }
                    .pos(10 + i * (tabW + gap), 24)
                    .size(tabW, 20)
                    .build()
            tabButtons[t] = addRenderableWidget(btn)
        }

        val searchBox = EditBox(font, 10, 48, width - 20, 20, Component.translatable("text.observable.search"))
        searchBox.value = search
        searchBox.setHint(Component.translatable("text.observable.search"))
        searchBox.setResponder {
            search = it
            rebuildList()
        }
        addRenderableWidget(searchBox)

        val listTop = 72
        val listHeight = height - listTop - 28
        val reportList = ReportList(minecraft, width, listHeight, listTop, 24)
        list = reportList
        addRenderableWidget(reportList)

        addRenderableWidget(
            Button.builder(Component.translatable("gui.back")) {
                minecraft.setScreen(ObservableClient.PROFILE_SCREEN)
            }
                .pos(width / 2 - 50, height - 24)
                .size(100, 20)
                .build(),
        )

        refreshTabs()
        rebuildList()
    }

    private fun refreshTabs() {
        tabButtons.forEach { (t, btn) -> btn.active = t != tab }
    }

    private fun rebuildList() {
        list?.rebuild(tab, search.lowercase())
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, delta)
        graphics.text(font, title, width / 2 - font.width(title) / 2, 8, 0xFFFFFFFF.toInt(), true)
    }

    override fun keyPressed(event: net.minecraft.client.input.KeyEvent): Boolean {
        if (ObservableClient.KEY_OPEN_SETTINGS.matches(event)) {
            onClose()
            return true
        }
        return super.keyPressed(event)
    }
}

class ReportList(mc: Minecraft, width: Int, height: Int, y: Int, itemHeight: Int) :
    ContainerObjectSelectionList<ReportList.Row>(mc, width, height, y, itemHeight) {
    override fun getRowWidth() = this.width - 16

    fun rebuild(tab: ReportScreen.Tab, query: String) {
        clearEntries()
        val data = Observable.RESULTS
        if (data == null) {
            addEntry(LineRow(Component.translatable("text.observable.no_results").string))
            return
        }
        when (tab) {
            ReportScreen.Tab.INDIVIDUAL -> addIndividual(data, query)
            ReportScreen.Tab.CHUNKS -> addChunks(data, query)
            ReportScreen.Tab.AGGREGATE -> addAggregate(data, query)
            ReportScreen.Tab.TRACES -> addTraces(data, query)
            ReportScreen.Tab.INFO -> addInfo(query)
        }
    }

    private fun matches(query: String, vararg parts: Any): Boolean {
        if (query.isEmpty()) return true
        return parts.joinToString(" ").lowercase().contains(query)
    }

    private fun micros(rateNanos: Double) = (rateNanos / 1000.0).roundToInt()

    private fun rateWithTicks(rateNanos: Double, ticks: Int) = "${micros(rateNanos)} µs/t ($ticks ticks)"

    private fun addIndividual(data: ProfilingData, query: String) {
        val dims = (data.entities.keys + data.blocks.keys).toSortedSet(compareBy { it.toString() })
        if (dims.isEmpty()) {
            addEntry(LineRow(Component.translatable("text.observable.no_results").string))
            return
        }
        for (dim in dims) {
            val rows = mutableListOf<Pair<ProfilingData.Entry, Boolean>>()
            data.entities[dim].orEmpty().forEach { rows.add(it to true) }
            data.blocks[dim].orEmpty().forEach { rows.add(it to false) }
            rows.sortByDescending { it.first.rate }
            val filtered =
                rows.filter { (e, _) ->
                    matches(query, e.type, e.position.x, e.position.y, e.position.z, dim)
                }
            val total = filtered.sumOf { it.first.rate }
            addEntry(
                LineRow(
                    Component.translatable(
                        "text.observable.report_entries",
                        dim.toString(),
                        micros(total).toString(),
                        data.ticks.toString(),
                    ).string,
                    header = true,
                ),
            )
            filtered.forEach { (entry, isEntity) ->
                addEntry(VisitRow(dim, entry, isEntity))
            }
        }
    }

    private fun addChunks(data: ProfilingData, query: String) {
        val dims = (data.entities.keys + data.blocks.keys).toSortedSet(compareBy { it.toString() })
        if (dims.isEmpty()) {
            addEntry(LineRow(Component.translatable("text.observable.no_results").string))
            return
        }
        for (dim in dims) {
            data class ChunkAgg(var rate: Double = 0.0, var visit: BlockPos = BlockPos.ZERO, var best: Double = -1.0)
            val map = HashMap<ChunkPos, ChunkAgg>()
            fun acc(entry: ProfilingData.Entry) {
                val cp = ChunkPos.containing(entry.position)
                val agg = map.getOrPut(cp) { ChunkAgg() }
                agg.rate += entry.rate
                if (entry.rate > agg.best) {
                    agg.best = entry.rate
                    agg.visit = entry.position
                }
            }
            data.entities[dim].orEmpty().forEach(::acc)
            data.blocks[dim].orEmpty().forEach(::acc)
            val sorted = map.entries.sortedByDescending { it.value.rate }
            val filtered =
                sorted.filter { (cp, agg) ->
                    matches(query, cp.x, cp.z, dim, agg.visit.x, agg.visit.y, agg.visit.z)
                }
            val total = filtered.sumOf { it.value.rate }
            addEntry(
                LineRow(
                    Component.translatable(
                        "text.observable.report_chunks",
                        dim.toString(),
                        micros(total).toString(),
                        filtered.size.toString(),
                    ).string,
                    header = true,
                ),
            )
            filtered.forEach { (cp, agg) ->
                addEntry(ChunkRow(dim, cp, agg.rate, agg.visit))
            }
        }
    }

    private fun addAggregate(data: ProfilingData, query: String) {
        data class Agg(var rate: Double = 0.0, var ticks: Int = 0)
        val map = HashMap<String, Agg>()
        fun acc(entry: ProfilingData.Entry) {
            val agg = map.getOrPut(entry.type) { Agg() }
            agg.rate += entry.rate
            agg.ticks += entry.ticks
        }
        data.entities.values.flatten().forEach(::acc)
        data.blocks.values.flatten().forEach(::acc)
        val sorted = map.entries.sortedByDescending { it.value.rate }
        val filtered = sorted.filter { (type, agg) -> matches(query, type, agg.ticks) }
        if (filtered.isEmpty()) {
            addEntry(LineRow(Component.translatable("text.observable.no_results").string))
            return
        }
        filtered.forEach { (type, agg) ->
            addEntry(LineRow("$type   ${rateWithTicks(agg.rate, agg.ticks)}"))
        }
    }

    private fun addTraces(data: ProfilingData, query: String) {
        val root = data.traces
        if (root == null) {
            addEntry(LineRow(Component.translatable("text.observable.no_traces").string))
            return
        }
        val lines = mutableListOf<String>()
        fun walk(node: ProfilingData.SerializedTraceMap, depth: Int) {
            val indent = "  ".repeat(depth)
            val line = "$indent${node.className}::${node.methodName}  ${node.count}"
            if (matches(query, node.className, node.methodName, node.count)) {
                lines.add(line)
            }
            node.children.forEach { walk(it, depth + 1) }
        }
        walk(root, 0)
        if (lines.isEmpty()) {
            addEntry(LineRow(Component.translatable("text.observable.no_traces").string))
        } else {
            lines.forEach { addEntry(LineRow(it)) }
        }
    }

    private fun addInfo(query: String) {
        val text = Observable.RESULTS_DIAGNOSTICS.ifBlank { Component.translatable("text.observable.no_results").string }
        val lines = text.split('\n')
        val filtered = if (query.isEmpty()) lines else lines.filter { it.lowercase().contains(query) }
        if (filtered.isEmpty()) {
            addEntry(LineRow(Component.translatable("text.observable.no_results").string))
        } else {
            filtered.forEach { addEntry(LineRow(it.ifEmpty { " " })) }
        }
    }

    inner class LineRow(private val text: String, private val header: Boolean = false) : Row() {
        override fun extractContent(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, hovered: Boolean, a: Float) {
            val color = if (header) 0xFFFFFF55.toInt() else 0xFFFFFFFF.toInt()
            graphics.text(minecraft.font, text, getContentX(), getContentYMiddle() - 4, color, !header)
        }

        override fun children(): List<GuiEventListener> = emptyList()

        override fun narratables(): List<NarratableEntry> = emptyList()
    }

    inner class VisitRow(
        private val dim: Identifier,
        private val entry: ProfilingData.Entry,
        private val isEntity: Boolean,
    ) : Row() {
        private val visit =
            Button.builder(Component.translatable("text.observable.visit")) {
                if (isEntity && entry.entityId != null) {
                    ReportTeleport.entity(dim, entry.entityId)
                } else {
                    ReportTeleport.position(dim, entry.position)
                }
            }
                .size(50, 20)
                .build()

        override fun extractContent(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, hovered: Boolean, a: Float) {
            visit.setPosition(getContentRight() - visit.width, getContentY() - 1)
            visit.extractRenderState(graphics, mouseX, mouseY, a)
            val pos = "(${entry.position.x}, ${entry.position.y}, ${entry.position.z})"
            val line = "${entry.type}   ${rateWithTicks(entry.rate, entry.ticks)}   $pos"
            graphics.text(minecraft.font, line, getContentX(), getContentYMiddle() - 4, 0xFFFFFFFF.toInt(), true)
        }

        override fun children(): List<GuiEventListener> = listOf(visit)

        override fun narratables(): List<NarratableEntry> = listOf(visit)
    }

    inner class ChunkRow(
        private val dim: Identifier,
        private val chunk: ChunkPos,
        private val rate: Double,
        private val visitPos: BlockPos,
    ) : Row() {
        private val visit =
            Button.builder(Component.translatable("text.observable.visit")) {
                ReportTeleport.position(dim, visitPos)
            }
                .size(50, 20)
                .build()

        override fun extractContent(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, hovered: Boolean, a: Float) {
            visit.setPosition(getContentRight() - visit.width, getContentY() - 1)
            visit.extractRenderState(graphics, mouseX, mouseY, a)
            val line = "(${chunk.x}, ${chunk.z})   ${micros(rate)} µs/t"
            graphics.text(minecraft.font, line, getContentX(), getContentYMiddle() - 4, 0xFFFFFFFF.toInt(), true)
        }

        override fun children(): List<GuiEventListener> = listOf(visit)

        override fun narratables(): List<NarratableEntry> = listOf(visit)
    }

    abstract inner class Row : ContainerObjectSelectionList.Entry<Row>()
}
