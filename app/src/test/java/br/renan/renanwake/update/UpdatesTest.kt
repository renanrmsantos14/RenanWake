package br.renan.renanwake.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdatesTest {
    private val base = "https://github.com/renanrmsantos14/RenanWake/releases/download/v0.0.31/"
    private val assets = mapOf(
        "renanwake-v0.0.31.apk" to "${base}renanwake-v0.0.31.apk",
        "renanwake-v0.0.31.apk.sha256" to "${base}renanwake-v0.0.31.apk.sha256",
    )

    @Test
    fun tagViraNumeroDoBuild() {
        assertEquals(31, Updates.buildOf("v0.0.31"))
        assertNull(Updates.buildOf("v1.2.3"))
        assertNull(Updates.buildOf("0.0.31"))
    }

    @Test
    fun releaseComApkESha256EAceito() {
        val release = Updates.release("v0.0.31", assets)
        assertEquals(Release("0.0.31", 31, "${base}renanwake-v0.0.31.apk", "${base}renanwake-v0.0.31.apk.sha256"), release)
    }

    @Test
    fun releaseSemSha256OuDeOutroEnderecoERecusado() {
        assertNull(Updates.release("v0.0.31", assets - "renanwake-v0.0.31.apk.sha256"))
        assertNull(Updates.release("v0.0.31", assets + ("renanwake-v0.0.31.apk" to "https://exemplo.com/x.apk")))
        assertNull(Updates.release("v0.0.31", emptyMap()))
    }

    @Test
    fun sha256SaiDoFormatoDoSha256sum() {
        val hex = "a".repeat(64)
        assertEquals(hex, Updates.parseSha256("${hex.uppercase()}  renanwake-v0.0.31.apk\n"))
        assertNull(Updates.parseSha256("não é um hash"))
    }
}
