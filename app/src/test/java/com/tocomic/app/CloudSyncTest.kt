package com.tocomic.app

import com.tocomic.app.data.CloudSyncManager
import com.tocomic.app.data.CloudSyncStore
import com.tocomic.app.model.CloudLink
import com.tocomic.app.model.CloudRole
import com.tocomic.app.model.CloudState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudSyncTest {

    @Test
    fun activityIdMustBeExactlyTwelveDigits() {
        assertTrue(CloudLink.isValidActivityId("123456789012"))
        assertTrue(CloudLink.isValidActivityId(" 123456789012 "))
        assertFalse("少一位", CloudLink.isValidActivityId("12345678901"))
        assertFalse("多一位", CloudLink.isValidActivityId("1234567890123"))
        assertFalse("含字母", CloudLink.isValidActivityId("12345678901a"))
        assertFalse("空串", CloudLink.isValidActivityId(""))
    }

    @Test
    fun statusFallsBackToLocalWhenNotLinked() {
        assertEquals(CloudState.Local, CloudSyncManager.statusOf(null))
        assertEquals(
            CloudState.Syncing,
            CloudSyncManager.statusOf(CloudLink("123456789012", CloudRole.Owner, CloudState.Syncing, 1, 0L))
        )
        assertEquals(
            CloudState.Local,
            CloudSyncManager.statusOf(CloudLink("123456789012", CloudRole.Member, CloudState.Local, 3, 0L))
        )
    }

    @Test
    fun linkMapRoundTrips() {
        val links = mapOf(
            "custom-1" to CloudLink("123456789012", CloudRole.Owner, CloudState.Syncing, 7, 111L),
            "custom-2" to CloudLink("999999999999", CloudRole.Member, CloudState.Local, 2, 222L)
        )
        val decoded = CloudSyncStore.decode(CloudSyncStore.encode(links))
        assertEquals(links, decoded)
    }

    // 存的绑定如果活动 ID 不合法，一律丢弃，避免把脏数据带进同步流程
    @Test
    fun decodeDropsInvalidActivityIds() {
        val raw = """{"version":1,"links":{"p1":{"activityId":"abc","role":"owner","state":"syncing","revision":1},"p2":{"activityId":"123456789012","role":"member","state":"syncing","revision":4}}}"""
        val decoded = CloudSyncStore.decode(raw)
        assertEquals(1, decoded.size)
        assertEquals("123456789012", decoded["p2"]?.activityId)
        assertEquals(CloudRole.Member, decoded["p2"]?.role)
        assertEquals(4, decoded["p2"]?.lastRevision)
    }

    @Test
    fun decodeOfBlankOrBrokenJsonIsEmpty() {
        assertTrue(CloudSyncStore.decode(null).isEmpty())
        assertTrue(CloudSyncStore.decode("").isEmpty())
        assertTrue(CloudSyncStore.decode("not json").isEmpty())
    }
}
