package com.tocomic.app

import com.tocomic.app.data.CustomVenue
import com.tocomic.app.data.GateKind
import com.tocomic.app.data.VenueMapCodec
import com.tocomic.app.data.VenueMapData
import com.tocomic.app.data.VenueMapRules
import com.tocomic.app.data.VenueMapState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VenueMapTest {

    @Test
    fun defaultMapHasEightNamedSlotsFromReference() {
        assertEquals(8, VenueMapData.slots.size)
        val state = VenueMapState(imported = true)
        assertEquals("1.1 同人馆", VenueMapRules.labelOf(state, VenueMapData.slots[0]))
        assertEquals("2.1 同人馆", VenueMapRules.labelOf(state, VenueMapData.slots[1]))
        assertEquals("3.1 同人馆", VenueMapRules.labelOf(state, VenueMapData.slots[2]))
        assertEquals("4.1 同人馆", VenueMapRules.labelOf(state, VenueMapData.slots[3]))
        assertEquals("5.1 企业馆", VenueMapRules.labelOf(state, VenueMapData.slots[4]))
        assertEquals("6.1 企业馆", VenueMapRules.labelOf(state, VenueMapData.slots[5]))
        assertEquals("7号馆", VenueMapRules.labelOf(state, VenueMapData.slots[6]))
        assertEquals("8.1 同人馆", VenueMapRules.labelOf(state, VenueMapData.slots[7]))
        // 默认不替用户选出入口
        assertNull(state.entryGate)
        assertNull(state.exitGate)
    }

    @Test
    fun disclaimerSaysCpspNotCp33() {
        assertTrue(VenueMapData.DISCLAIMER.contains("CPSP"))
        assertTrue(VenueMapData.DISCLAIMER.contains("不是 CP33"))
        // 参考图里的散场高峰/接驳车细说明不该被抄进地图数据
        val allText = VenueMapData.DISCLAIMER + VenueMapData.gates.joinToString { it.label } +
            VenueMapData.slots.joinToString { it.defaultLabel }
        assertFalse(allText.contains("接驳"))
        assertFalse(allText.contains("15:00"))
    }

    @Test
    fun renameAndResetVenue() {
        val base = VenueMapState(imported = true)
        val renamed = VenueMapRules.renameVenue(base, "h1", "  一号馆  ")
        assertEquals("一号馆", VenueMapRules.labelOf(renamed, VenueMapData.slots[0]))
        assertEquals("2.1 同人馆", VenueMapRules.labelOf(renamed, VenueMapData.slots[1]))
        // 改回默认名 = 恢复默认
        assertEquals(base, VenueMapRules.renameVenue(renamed, "h1", "1.1 同人馆"))
        // 清空 = 恢复默认
        assertEquals(base, VenueMapRules.renameVenue(renamed, "h1", "   "))
        // 显式恢复
        assertEquals(base, VenueMapRules.resetVenue(renamed, "h1"))
        // 名字限长 20
        val long = VenueMapRules.renameVenue(base, "h1", "一".repeat(50))
        assertEquals(20, VenueMapRules.labelOf(long, VenueMapData.slots[0]).length)
        // 未知 slot 不动
        assertEquals(base, VenueMapRules.renameVenue(base, "nope", "x"))
    }

    @Test
    fun addRenameRemoveCustomVenue() {
        val s0 = VenueMapState(imported = true)
        val s1 = VenueMapRules.addCustomVenue(s0)
        assertEquals(listOf(CustomVenue("custom-1", "新场馆")), s1.customVenues)
        val s2 = VenueMapRules.renameCustomVenue(s1, "custom-1", "1.1")
        assertEquals("1.1", s2.customVenues.single().label)
        val s3 = VenueMapRules.addCustomVenue(s2, "二楼 1.1")
        assertEquals(listOf("custom-1", "custom-2"), s3.customVenues.map { it.id })
        assertEquals("二楼 1.1", s3.customVenues[1].label)
        // 删一个再加，id 不复用旧号
        val s4 = VenueMapRules.removeCustomVenue(s3, "custom-2")
        assertEquals(1, s4.customVenues.size)
        val s5 = VenueMapRules.addCustomVenue(s4, "又加一个")
        assertEquals("custom-2", s5.customVenues.last().id)
        // 空名字不生效
        assertEquals(s2, VenueMapRules.renameCustomVenue(s2, "custom-1", "  "))
        // 上限
        var s = s0
        repeat(30) { s = VenueMapRules.addCustomVenue(s) }
        assertEquals(VenueMapRules.MAX_CUSTOM_VENUES, s.customVenues.size)
    }

    @Test
    fun gateSelectionValidatesKindAndCanBeCleared() {
        val s0 = VenueMapState(imported = true)
        val s1 = VenueMapRules.setEntryGate(s0, "entry-vip")
        assertEquals("entry-vip", s1.entryGate)
        assertNull(s1.exitGate)
        // 出口不能塞进入口字段
        assertNull(VenueMapRules.setEntryGate(s0, "exit-north").entryGate)
        assertNull(VenueMapRules.setExitGate(s0, "entry-vip").exitGate)
        val s2 = VenueMapRules.setExitGate(s1, "exit-east")
        assertEquals("exit-east", s2.exitGate)
        assertEquals("entry-vip", s2.entryGate)
        // 清除
        val cleared = VenueMapRules.setExitGate(s2, null)
        assertNull(cleared.exitGate)
        assertEquals("entry-vip", cleared.entryGate)
        assertNull(VenueMapRules.setEntryGate(s0, "not-a-gate").entryGate)
        assertEquals(5, VenueMapData.gatesOf(GateKind.Entry).size)
        assertEquals(4, VenueMapData.gatesOf(GateKind.Exit).size)
        assertEquals("VIP入口", VenueMapData.gateById("entry-vip")?.label)
    }

    @Test
    fun codecRoundTrip() {
        val original = VenueMapState(
            imported = true,
            labels = mapOf("h1" to "一号馆", "h7" to "二楼 7.1"),
            customVenues = listOf(CustomVenue("custom-1", "1.1"), CustomVenue("custom-2", "二楼")),
            entryGate = "entry-staff",
            exitGate = "exit-west"
        )
        val restored = VenueMapCodec.decode(VenueMapCodec.encode(original).toString())
        assertEquals(original, restored)
    }

    @Test
    fun codecToleratesBrokenInputAndUnknownValues() {
        assertEquals(VenueMapState(), VenueMapCodec.decode(null))
        assertEquals(VenueMapState(), VenueMapCodec.decode(""))
        assertEquals(VenueMapState(), VenueMapCodec.decode("not json"))
        assertEquals(VenueMapState(), VenueMapCodec.decode("""{"labels":"oops"}"""))

        val dirty = """{"imported":true,"labels":{"h1":"一号馆","ghost":"x","h2":"2.1 同人馆"},""" +
            """"customVenues":[{"id":"c1","label":"1.1"},{"id":"","label":"bad"},{"id":"c2","label":""}],""" +
            """"entryGate":"exit-north","exitGate":"exit-east"}"""
        val decoded = VenueMapCodec.decode(dirty)
        assertTrue(decoded.imported)
        assertEquals(mapOf("h1" to "一号馆"), decoded.labels)
        assertEquals(listOf(CustomVenue("c1", "1.1")), decoded.customVenues)
        // 把出口 id 填进入口字段会被拒掉
        assertNull(decoded.entryGate)
        assertEquals("exit-east", decoded.exitGate)
    }

    @Test
    fun normalizeVenueName() {
        assertEquals("1", VenueMapRules.normalizeVenueName("一号馆"))
        assertEquals("1", VenueMapRules.normalizeVenueName("１号馆"))
        assertEquals("2.1", VenueMapRules.normalizeVenueName(" 2.1 "))
        assertEquals("2.1同人", VenueMapRules.normalizeVenueName("２.１ 同人馆"))
        assertEquals("5.1企业", VenueMapRules.normalizeVenueName("5.1企业馆"))
        assertEquals("3", VenueMapRules.normalizeVenueName("叁"))
        assertEquals("vip", VenueMapRules.normalizeVenueName(" VIP "))
    }

    @Test
    fun venueMatchesHallByName() {
        // 主界面里叫 2.1 的展馆命中地图上的「2.1 同人馆」
        assertTrue(VenueMapRules.venueMatchesHall("2.1 同人馆", "2.1", ""))
        assertTrue(VenueMapRules.venueMatchesHall("1.1 同人馆", "", "1.1"))
        // 一号馆 ↔ 1号馆 / 1馆 / 1
        assertTrue(VenueMapRules.venueMatchesHall("1号馆", "壹", "一号馆"))
        assertTrue(VenueMapRules.venueMatchesHall("一号馆", "1", ""))
        // 企业馆
        assertTrue(VenueMapRules.venueMatchesHall("5.1 企业馆", "5.1", "5.1 企业馆"))
        // 不是同一个
        assertFalse(VenueMapRules.venueMatchesHall("1.1 同人馆", "1", "一号馆"))
        assertFalse(VenueMapRules.venueMatchesHall("5.1 企业馆", "6.1", "六号馆"))
        assertFalse(VenueMapRules.venueMatchesHall("", "1", "一号馆"))
        // 自定义场馆也能匹配
        assertTrue(VenueMapRules.venueMatchesHall("1.1", "1.1", ""))
        assertTrue(VenueMapRules.venueMatchesHall("二楼 1.1", "", "二楼 1.1"))
        // 未设置展馆（空）不命中任何场馆
        assertFalse(VenueMapRules.venueMatchesHall("2.1 同人馆", "", ""))
    }
}
