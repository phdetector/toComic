package com.tocomic.app

import com.tocomic.app.data.SnapshotCodec
import com.tocomic.app.model.Booth
import com.tocomic.app.model.BoothState
import com.tocomic.app.model.CustomBooth
import com.tocomic.app.model.HallMeta
import com.tocomic.app.model.ProjectSpec
import com.tocomic.app.model.TripSnapshot
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotCodecTest {

    private fun state(planned: Boolean = false, note: String = "", order: Int = Int.MAX_VALUE) =
        BoothState(note = note, planned = planned, planOrder = order, completed = planned)

    @Test
    fun withoutBoothRemovesBoothAndItsStateOnly() {
        val snapshot = TripSnapshot(
            states = mapOf(
                "A" to state(planned = true, note = "keep"),
                "B" to state(planned = true, note = "drop")
            ),
            customBooths = listOf(
                CustomBooth("A", "E3", "01", "保留"),
                CustomBooth("B", "E3", "02", "删除", planned = true, note = "drop")
            ),
            hallMeta = mapOf("E3" to HallMeta("三号馆", ""))
        )

        val next = SnapshotCodec.withoutBooth(snapshot, "B")

        assertEquals(setOf("A"), next.states.keys)
        assertEquals(listOf("A"), next.customBooths.map { it.id })
        assertEquals("keep", next.states.getValue("A").note)
        assertEquals(snapshot.hallMeta, next.hallMeta)
    }

    @Test
    fun exportFilterKeepsFavoritesOnlyWhenRequested() {
        val snapshot = TripSnapshot(
            states = mapOf("A" to state(planned = true, order = 3)),
            customBooths = listOf(CustomBooth("c1", "E3", "01", "自定义", planned = true, planOrder = 1))
        )

        val kept = SnapshotCodec.exportFilter(snapshot, keepFavorites = true)
        assertTrue(kept.states.getValue("A").planned)
        assertTrue(kept.customBooths.first().planned)
        assertFalse("导出必须重置完成状态", kept.states.getValue("A").completed)
        assertEquals(3L, kept.states.getValue("A").planOrder.toLong())

        val dropped = SnapshotCodec.exportFilter(snapshot, keepFavorites = false)
        assertFalse(dropped.states.getValue("A").planned)
        assertFalse(dropped.customBooths.first().planned)
    }

    @Test
    fun mergeKeepExistingNeverRemovesLocalFavorite() {
        val previous = state(planned = true, order = 1)
        val incoming = state(planned = false)

        val merged = SnapshotCodec.mergeKeepExisting(previous, incoming)
        assertTrue("导入不含收藏的文件不能取消本地收藏", merged.planned)
        assertEquals(1L, merged.planOrder.toLong())
    }

    @Test
    fun mergeKeepExistingAcceptsIncomingFavorite() {
        val merged = SnapshotCodec.mergeKeepExisting(
            state(planned = false, order = Int.MAX_VALUE),
            state(planned = true, order = 5)
        )
        assertTrue(merged.planned)
        assertEquals(5L, merged.planOrder.toLong())
    }

    @Test
    fun mergeKeepExistingCoversCustomBooths() {
        val previous = CustomBooth("c1", "E3", "01", "自定义", planned = true, planOrder = 2)
        val incoming = CustomBooth("c1", "E3", "01", "自定义", planned = false)
        assertTrue(SnapshotCodec.mergeKeepExisting(previous, incoming).planned)
    }

    @Test
    fun decodeLegacyV4WithoutHalls() {
        val v4 = JSONObject().apply {
            put("version", 4)
            put(
                "items",
                JSONArray().put(
                    JSONObject().apply {
                        put("id", "A")
                        put("planned", true)
                    }
                )
            )
            put("customBooths", JSONArray())
            put("booths", JSONArray())
        }.toString()

        val decoded = SnapshotCodec.decode(v4)
        assertTrue(decoded.states.getValue("A").planned)
        assertTrue(decoded.hallMeta.isEmpty())
    }

    @Test
    fun encodeDecodeRoundTripKeepsFavoritesAndHallMeta() {
        val snapshot = TripSnapshot(
            states = mapOf("A" to state(planned = true, note = "备注", order = 2)),
            hallMeta = mapOf("E3" to HallMeta("潮流生活", "主舞台"))
        )

        val encoded = SnapshotCodec.encode(SnapshotCodec.exportFilter(snapshot, keepFavorites = true))
        assertEquals(SnapshotCodec.VERSION.toLong(), encoded.getInt("version").toLong())

        val decoded = SnapshotCodec.decode(encoded.toString())
        assertTrue(decoded.states.getValue("A").planned)
        assertEquals(2L, decoded.states.getValue("A").planOrder.toLong())
        assertEquals(HallMeta("潮流生活", "主舞台"), decoded.hallMeta["E3"])
    }

    @Test
    fun hallMetaKeysAreUppercasedAndBlanksDropped() {
        val v5 = JSONObject().apply {
            put("version", 5)
            put("items", JSONArray())
            put("customBooths", JSONArray())
            put("booths", JSONArray())
            put(
                "halls",
                JSONArray()
                    .put(JSONObject().apply { put("id", " e3 "); put("title", "主舞台"); put("subtitle", "") })
                    .put(JSONObject().apply { put("id", "N1"); put("title", ""); put("subtitle", "") })
            )
        }.toString()

        val decoded = SnapshotCodec.decode(v5)
        assertEquals(HallMeta("主舞台", ""), decoded.hallMeta["E3"])
        assertFalse("名称与备注都空的不应保留", decoded.hallMeta.containsKey("N1"))
    }

    @Test
    fun projectSpecRoundTripsThroughEncodeDecode() {
        val snapshot = TripSnapshot(
            project = ProjectSpec(id = "custom-1", title = "CP32 上海", subtitle = "国家会展中心", year = "2026", note = "备注")
        )
        val encoded = SnapshotCodec.encode(SnapshotCodec.exportFilter(snapshot, keepFavorites = true))
        assertEquals(SnapshotCodec.VERSION.toLong(), encoded.getInt("version").toLong())

        val decoded = SnapshotCodec.decode(encoded.toString())
        assertEquals("CP32 上海", decoded.project?.title)
        assertEquals("custom-1", decoded.project?.id)
        assertEquals("2026", decoded.project?.year)
    }

    @Test
    fun missingProjectSpecStaysNull() {
        val v5 = """{"version":5,"items":[],"customBooths":[],"booths":[],"halls":[]}"""
        assertNull(SnapshotCodec.decode(v5).project)
    }

    @Test
    fun asCustomProjectConvertsBuiltInBooths() {
        val snapshot = TripSnapshot(
            states = mapOf("NZ-12-6" to state(planned = true, note = "备注")),
            booths = listOf(Booth("NZ-12-6", "NZ", "12-6", "Wayway")),
            project = ProjectSpec(id = "chinajoy-2026", title = "ChinaJoy 2026")
        )

        val converted = SnapshotCodec.asCustomProject(snapshot)
        assertEquals(1, converted.customBooths.size)
        assertEquals("Wayway", converted.customBooths.first().name)
        assertEquals("NZ", converted.customBooths.first().hallId)
        assertTrue("收藏要跟着转过去", converted.customBooths.first().planned)
        assertTrue(converted.booths.isEmpty())
        assertNull("转成自定义项目后不再带内置项目信息", converted.project)
    }

    @Test
    fun asCustomProjectSurvivesRoundTrip() {
        val snapshot = TripSnapshot(
            states = mapOf("NZ-12-6" to state(planned = true)),
            booths = listOf(Booth("NZ-12-6", "NZ", "12-6", "Wayway"))
        )
        val roundTripped = SnapshotCodec.decode(
            SnapshotCodec.encode(SnapshotCodec.asCustomProject(snapshot)).toString()
        )
        assertEquals(1, roundTripped.customBooths.size)
        assertTrue(roundTripped.states.getValue("NZ-12-6").planned)
    }

    private val legacyImportNote =
        "活动: CP32-二期\n社团: 百川社\n入场: 2026-05-04\n来源: https://www.allcpp.cn/d/281927.do"

    @Test
    fun stripLegacyImportNoteRemovesEventAndTime() {
        assertEquals(
            "社团: 百川社\n来源: https://www.allcpp.cn/d/281927.do",
            SnapshotCodec.stripLegacyImportNote(legacyImportNote)
        )
    }

    @Test
    fun stripLegacyImportNoteIsIdempotent() {
        val once = SnapshotCodec.stripLegacyImportNote(legacyImportNote)
        assertEquals(once, SnapshotCodec.stripLegacyImportNote(once))
    }

    @Test
    fun stripLegacyImportNoteLeavesHandWrittenNotesAlone() {
        val mine = "活动: 自建活动\n门口集合"
        assertEquals(mine, SnapshotCodec.stripLegacyImportNote(mine))
    }

    @Test
    fun normalizeMigratesLegacyImportNotes() {
        val snapshot = TripSnapshot(
            states = mapOf("c1" to state(note = legacyImportNote)),
            customBooths = listOf(
                CustomBooth("c1", "叁", "叁A11", "某展品", note = legacyImportNote)
            )
        )

        val normalized = SnapshotCodec.normalize(snapshot)
        val boothNote = normalized.customBooths.first().note
        val stateNote = normalized.states.getValue("c1").note

        assertFalse("展台备注里的活动名要清掉", boothNote.contains("活动:"))
        assertFalse("展台备注里的入场时间要清掉", boothNote.contains("入场:"))
        assertTrue(boothNote.contains("社团: 百川社"))
        assertFalse("状态里的同名备注也要清", stateNote.contains("活动:"))
        assertTrue(stateNote.contains("社团: 百川社"))
    }
}
