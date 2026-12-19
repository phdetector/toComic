package com.tocomic.app

import com.tocomic.app.data.CppEvent
import com.tocomic.app.data.CppExhibit
import com.tocomic.app.data.CppImport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CppImportTest {

    private fun event(
        id: String = "7040",
        position: String,
        positionName: String = "",
        eventName: String = "CP32-一期",
        circleName: String = "百川社",
        enterTime: String = "2026-05-01",
        isEnded: Boolean = true
    ) = CppEvent(id, position, eventName, circleName, enterTime, isEnded, positionName)

    // ---- 真实接口返回（2026-12-06 抓取，三个 icp.red 短链的跳转目标） ----

    private val joined1858674 =
        """{"result":[{"eventId":7976,"position_name":"LUULUU","isend":1,"doujinshi_id":1858674,"eventName":"沪上橘香only2.0","circleId":480778,"position":"B09","circleName":"LUULUU","enterTime":"2026-10-05"},""" +
            """{"eventId":8020,"position_name":"LUULUU","isend":1,"doujinshi_id":1858674,"eventName":"第四届苏州百合Only","circleId":480778,"position":"A23","circleName":"LUULUU","enterTime":"2026-10-04"}],""" +
            """"message":"","isSuccess":true}"""

    private val joined1870291 =
        """{"result":[{"eventId":8244,"position_name":"鹊巢","isend":0,"doujinshi_id":1870291,"eventName":"COMICUP 33","circleId":8555,"position":"摊位未抽中","circleName":"鹊巢","enterTime":"2026-12-26"}],""" +
            """"message":"","isSuccess":true}"""

    private val joined1954395 =
        """{"result":[{"eventId":8353,"position_name":"杏豆杏大杂烩","isend":1,"doujinshi_id":1954395,"eventName":"南京·橘橘橘only6","circleId":701527,"position":"D4","circleName":"想吃杏豆","enterTime":"2026-12-05"}],""" +
            """"message":"","isSuccess":true}"""

    private fun exhibit(id: String, title: String, joined: String) =
        CppExhibit(id, title, CppImport.parseJoinedEvents(joined))

    // ---- 短链 ----

    @Test
    fun shortLinkAcceptsUnderscoreAndLeadingHyphen() {
        // 站点短码没有字符集保证：下划线、开头连字符都是合法的
        assertTrue(CppImport.isShortLink("https://icp.red/ffueBJ_yy"))
        assertTrue(CppImport.isShortLink("https://icp.red/-CrXbhIRd"))
        assertTrue(CppImport.isShortLink("https://icp.red/fozzcansz"))
        // 用户经常直接粘没有协议头的
        assertTrue(CppImport.isShortLink("icp.red/qkSBTvItA"))
        assertTrue(CppImport.isShortLink("  https://icp.red/qkSBTvItA/  "))
        assertFalse(CppImport.isShortLink("https://www.allcpp.cn/d/1756967.do"))
        assertFalse("路径里带 icp.red 不算", CppImport.isShortLink("https://example.com/icp.red/abc"))
        assertFalse(CppImport.isShortLink(""))
    }

    @Test
    fun parsesExhibitIdFromEveryLinkShape() {
        assertEquals("1858674", CppImport.exhibitIdFromUrl("https://www.allcpp.cn/d/1858674.do"))
        assertEquals("1870291", CppImport.exhibitIdFromUrl("https://www.allcpp.cn/d/1870291.do?from=share"))
        assertEquals(
            "1954395",
            CppImport.exhibitIdFromUrl("https://www.allcpp.cn/allcpp/djs/detail.do?doujinshiID=1954395")
        )
        assertNull(CppImport.exhibitIdFromUrl("https://icp.red/ffueBJ_yy"))
    }

    // ---- 摊位号 ----

    @Test
    fun placeholderPositionCountsAsNoBoothNumber() {
        assertFalse("还没抽签的占位串", CppImport.positionIsAnnounced("摊位未抽中"))
        assertFalse(CppImport.positionIsAnnounced("摊位未公布"))
        assertFalse(CppImport.positionIsAnnounced("待定"))
        assertFalse(CppImport.positionIsAnnounced(""))
        assertTrue(CppImport.positionIsAnnounced("叁A11叁A12"))
        assertTrue(CppImport.positionIsAnnounced("B09"))
        assertTrue(CppImport.positionIsAnnounced("D4"))
        assertNull(CppImport.hallIdFromPosition("摊位未抽中"))
    }

    @Test
    fun hallPrefixComesFromLeadingCjkOfPosition() {
        // 报告里的真实摊位号样本
        assertEquals("叁", CppImport.hallIdFromPosition("叁A11叁A12"))
        assertEquals("叁", CppImport.hallIdFromPosition("叁I48"))
        assertEquals("叁", CppImport.hallIdFromPosition("叁L01叁L02"))
        // 纯 ASCII 摊位号推不出展馆
        assertNull(CppImport.hallIdFromPosition("A11"))
        assertNull(CppImport.hallIdFromPosition(""))
    }

    @Test
    fun picksOneParticipationRecordSoExhibitBelongsToExactlyOneHall() {
        // 对照样本 281927 的真实形态：跨 5 条记录
        val events = listOf(
            event("7040", "叁A11叁A12", eventName = "CP32-一期", enterTime = "2026-05-01"),
            event("7042", "叁A11叁A12", eventName = "CP32-二期", enterTime = "2026-05-04"),
            event("7030", "叁I48", eventName = "CP32Pre", enterTime = "2025-12-27"),
            event("6300", "叁L01叁L02", eventName = "CP30 D1", enterTime = "2024-10-03")
        )
        val chosen = CppImport.chooseEvent(events)
        assertEquals("CP32-二期", chosen?.eventName)
        val exhibit = CppExhibit("281927", "某展品", events)
        // 无论有几条记录，最终只落一个展馆
        assertEquals("叁", exhibit.hallId)
        assertEquals("叁A11叁A12", exhibit.boothCode)
    }

    @Test
    fun prefersOngoingRecordOverEndedOne() {
        val events = listOf(
            event("1", "叁A11", eventName = "已结束的展", enterTime = "2025-01-01", isEnded = true),
            event("2", "壹B22", eventName = "进行中的展", enterTime = "2027-01-01", isEnded = false)
        )
        val chosen = CppImport.chooseEvent(events)
        assertEquals("进行中的展", chosen?.eventName)
        assertEquals("壹", CppImport.hallIdFromPosition(chosen!!.position))
    }

    @Test
    fun dedupesJoinedEventResultsAcrossIsnew() {
        val isnew0 = """{"result":[{"eventId":7040,"position":"叁A11","eventName":"CP32-一期","isend":1}]}"""
        val isnew2 =
            """{"result":[{"eventId":7040,"position":"叁A11","eventName":"CP32-一期","isend":1},""" +
                """{"eventId":7042,"position":"叁B22","eventName":"CP32-二期","isend":1}]}"""
        val merged = CppImport.dedupeEvents(
            CppImport.parseJoinedEvents(isnew0) + CppImport.parseJoinedEvents(isnew2)
        )
        assertEquals(2, merged.size)
        assertEquals("叁B22", merged[1].position)
    }

    @Test
    fun parsesDetailTitleFromEnvelope() {
        val body = """{"result":{"doujinshiId":1756967,"name":"欢迎来到海特洛市"},"message":"","isSuccess":true}"""
        assertEquals("欢迎来到海特洛市", CppImport.parseDetailTitle(body))
        assertNull(CppImport.parseDetailTitle("""{"errorCode":403,"isSuccess":false}"""))
        assertNull(CppImport.parseDetailTitle("not json"))
    }

    @Test
    fun readsPositionNameSeparatelyFromCircleName() {
        // 1954395：摊位名「杏豆杏大杂烩」和社团名「想吃杏豆」不是一回事
        val parsed = CppImport.parseJoinedEvents(joined1954395).single()
        assertEquals("杏豆杏大杂烩", parsed.positionName)
        assertEquals("想吃杏豆", parsed.circleName)
        assertEquals("D4", parsed.position)
    }

    // ---- 展品 -> 展台 ----

    @Test
    fun boothNameComesFromPositionNameAndTitleMovesToNote() {
        val booth = CppImport.toCustomBooth(exhibit("1954395", "黑琴转体贴", joined1954395))
        assertEquals(CppImport.DEFAULT_HALL_ID, booth.hallId)
        assertEquals("D4", booth.boothCode)
        assertEquals("杏豆杏大杂烩", booth.name)
        assertTrue(booth.note.contains("展品: 黑琴转体贴"))
        assertTrue("摊位名和社团名不同，社团要保留", booth.note.contains("社团: 想吃杏豆"))
        assertTrue(booth.note.contains("来源: https://www.allcpp.cn/d/1954395.do"))
    }

    @Test
    fun unannouncedPositionFallsBackToPendingCode() {
        // 1870291：COMICUP 33 还没抽签，position 是「摊位未抽中」
        val booth = CppImport.toCustomBooth(
            exhibit("1870291", "[COJ伪角色桌LOG]某不科学的金酒狂热", joined1870291)
        )
        assertEquals(CppImport.DEFAULT_HALL_ID, booth.hallId)
        assertEquals(CppImport.PENDING_BOOTH_CODE, booth.boothCode)
        assertEquals("待定", booth.boothCode)
        assertEquals("鹊巢", booth.name)
        assertTrue(booth.note.contains("摊位号: 摊位未抽中"))
        assertFalse("社团名和摊位名一样，不重复写", booth.note.contains("社团:"))
    }

    @Test
    fun announcedPositionKeepsRawBoothCode() {
        // 1858674：两场都结束，取入场日期更新的 B09
        val booth = CppImport.toCustomBooth(
            exhibit("1858674", "某科学的超电磁炮黑琴花嫁双闪吧唧", joined1858674)
        )
        assertEquals(CppImport.DEFAULT_HALL_ID, booth.hallId)
        assertEquals("B09", booth.boothCode)
        assertEquals("LUULUU", booth.name)
        assertTrue(booth.note.contains("展品: 某科学的超电磁炮黑琴花嫁双闪吧唧"))
        assertFalse(booth.note.contains("摊位号:"))
    }

    @Test
    fun cjkPrefixedPositionBecomesHall() {
        val booth = CppImport.toCustomBooth(
            CppExhibit(
                "281927",
                "某展品",
                listOf(event("7042", "叁A11叁A12", positionName = "百川社", enterTime = "2026-05-04"))
            )
        )
        assertEquals("叁", booth.hallId)
        assertEquals("叁A11叁A12", booth.boothCode)
        assertEquals("百川社", booth.name)
        // 活动名称与入场时间不写进备注
        assertFalse(booth.note.contains("CP32"))
        assertFalse(booth.note.contains("2026-05-04"))
    }

    @Test
    fun exhibitWithoutParticipationRecordFallsBackToTitle() {
        val booth = CppImport.toCustomBooth(CppExhibit("1756967", "图集·欢迎来到海特洛市", emptyList()))
        assertEquals(CppImport.DEFAULT_HALL_ID, booth.hallId)
        assertEquals(CppImport.PENDING_BOOTH_CODE, booth.boothCode)
        // 没有摊位名，展台名退到展品标题
        assertEquals("图集·欢迎来到海特洛市", booth.name)
        assertTrue(booth.note.contains("暂无参展记录"))
        assertFalse("名字就是标题时不再重复写一行展品", booth.note.contains("展品:"))
        assertTrue(booth.note.contains("来源: https://www.allcpp.cn/d/1756967.do"))
    }
}
