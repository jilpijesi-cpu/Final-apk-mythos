package com.build.mythos.cc

import com.build.mythos.ToolDocs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prompt sistem menempatkan aturan global tunggal di paling atas, daftar alat lengkap, dan format mesin tanpa aturan ganda. */
class PromptMethodTest {
    private fun prompts(): List<String> {
        val reg = ToolRegistry.default(withBuild = false)
        return listOf(
            Protocol.systemPrompt(reg, canBuild = false),
            Protocol.systemPrompt(reg, canBuild = true),
            Protocol.systemPrompt(reg, canBuild = false, native = true),
            Protocol.systemPrompt(reg, canBuild = false, planMode = true),
        )
    }

    @Test fun aturanGlobalDiBagianPalingAtasSemuaMode() {
        for (p in prompts()) {
            val idxGlobal = p.indexOf(ToolDocs.ATURAN_KERJA_GLOBAL)
            val idxRoster = p.indexOf("# Your complete tool roster")
            val idxFormat = p.indexOf("# Tool format")
            assertTrue("ATURAN_KERJA_GLOBAL harus ada di prompt", idxGlobal >= 0)
            assertTrue("ATURAN_KERJA_GLOBAL harus sebelum daftar alat", idxGlobal < idxRoster)
            assertTrue("Daftar alat harus sebelum format alat", idxRoster < idxFormat)
        }
    }

    @Test fun tidakAdaAturanPerilakuGandaDiProtocol() {
        for (p in prompts()) {
            assertFalse(p.contains("# Tone and style"))
            assertFalse(p.contains("# Doing tasks"))
            assertFalse(p.contains("# Investigating, fixing and auditing"))
            assertFalse(p.contains("# More tools you have"))
            assertFalse(p.contains("# Task management"))
        }
    }

    @Test fun formatPanggilanAlatDanAntiKaranganTetapAda() {
        val textPrompt = Protocol.systemPrompt(ToolRegistry.default(withBuild = false), canBuild = false, native = false)
        val nativePrompt = Protocol.systemPrompt(ToolRegistry.default(withBuild = false), canBuild = false, native = true)
        assertTrue(textPrompt.contains("<tool_use>"))
        assertTrue(textPrompt.contains("<tool_result>"))
        assertTrue(nativePrompt.contains("structured tool-calling interface"))
        for (p in listOf(textPrompt, nativePrompt)) {
            assertTrue(p.contains("HONESTY:"))
            assertTrue(p.contains("never fabricate numbers"))
            assertTrue(p.contains("Change only what was requested"))
            assertTrue(p.contains("Never write <tool_result>"))
        }
    }
}
