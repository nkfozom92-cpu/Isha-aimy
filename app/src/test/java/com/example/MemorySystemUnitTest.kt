package com.example

import com.example.ai.DeviceActionType
import com.example.ai.PlanParser
import com.example.memory.MemoryActionType
import com.example.memory.MemoryCategory
import com.example.memory.MemoryDetector
import com.example.memory.MemoryItem
import com.example.memory.SensitiveDataGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MemorySystemUnitTest {

    @Test
    fun sensitiveDataGuardBlocksCredentialsAndAllowsNormalFacts() {
        assertNotNull(SensitiveDataGuard.check("Remember my password is secret123"))
        assertNotNull(SensitiveDataGuard.check("My OTP is 482910"))
        assertNotNull(SensitiveDataGuard.check("Save my UPI PIN 1234"))
        assertNotNull(SensitiveDataGuard.check("My API key is AIzaSyD1234567890abcdefghij"))
        assertNotNull(SensitiveDataGuard.check("Card number 4111 1111 1111 1111"))

        assertNull(SensitiveDataGuard.check("My favourite colour is blue."))
        assertNull(SensitiveDataGuard.check("I am building a YouTube channel about AI."))
        assertNull(SensitiveDataGuard.check("My assistant's name is ISHA."))
    }

    @Test
    fun memoryDetectorHandlesEnglishHinglishAndHindi() {
        val enSave = MemoryDetector.detectExplicitDirective("ISHA, remember that my favourite colour is blue.")
        assertNotNull(enSave)
        assertEquals(MemoryActionType.SAVE, enSave?.action)
        assertEquals("favourite_colour", enSave?.slotKey)
        assertEquals(MemoryCategory.PREFERENCE, enSave?.category)

        val hiSave = MemoryDetector.detectExplicitDirective("Mera favourite colour neela hai yaad rakhna")
        assertNotNull(hiSave)
        assertEquals(MemoryActionType.SAVE, hiSave?.action)
        assertEquals("favourite_colour", hiSave?.slotKey)

        val update = MemoryDetector.detectExplicitDirective("Change my favourite colour to purple.")
        assertNotNull(update)
        assertEquals(MemoryActionType.UPDATE, update?.action)
        assertEquals("favourite_colour", update?.slotKey)

        val delete = MemoryDetector.detectExplicitDirective("Forget my old YouTube project.")
        assertNotNull(delete)
        assertEquals(MemoryActionType.DELETE, delete?.action)
    }

    @Test
    fun memoryDetectorRetrievesAcrossLanguages() {
        val colourMemory = MemoryItem(
            id = 1L,
            category = MemoryCategory.PREFERENCE,
            slotKey = "favourite_colour",
            content = "My favourite colour is blue.",
            keywords = MemoryDetector.extractKeywords("My favourite colour is blue."),
            languageHint = "en",
            createdAt = 100L,
            updatedAt = 100L
        )
        val youtubeMemory = MemoryItem(
            id = 2L,
            category = MemoryCategory.PROJECT,
            slotKey = "youtube_project",
            content = "I am building a YouTube channel about AI.",
            keywords = MemoryDetector.extractKeywords("I am building a YouTube channel about AI."),
            languageHint = "en",
            createdAt = 200L,
            updatedAt = 200L
        )

        val hinglishRecall = MemoryDetector.rankRelevant(
            "Mera pasandida rang kya hai?",
            listOf(colourMemory, youtubeMemory)
        )
        assertTrue(hinglishRecall.isNotEmpty())
        assertEquals(1L, hinglishRecall.first().id)

        val devanagariRecall = MemoryDetector.rankRelevant(
            "मेरा यूट्यूब प्रोजेक्ट क्या है?",
            listOf(colourMemory, youtubeMemory)
        )
        assertTrue(devanagariRecall.isNotEmpty())
        assertEquals(2L, devanagariRecall.first().id)
    }

    @Test
    fun planParserParsesStructuredJsonAndFallsBackGracefully() {
        val json = """
            ```json
            {
              "reply": "Opening YouTube for you.",
              "memoryAction": {
                "type": "SAVE",
                "category": "PREFERENCE",
                "slotKey": "favourite_app",
                "content": "I prefer YouTube."
              },
              "actions": [
                {
                  "type": "OPEN_APP",
                  "target": "YouTube",
                  "requiresConfirmation": false
                }
              ]
            }
            ```
        """.trimIndent()
        val plan = PlanParser.parse(json)
        assertEquals("Opening YouTube for you.", plan.reply)
        assertEquals(MemoryActionType.SAVE, plan.memoryDirective.action)
        assertEquals(1, plan.actions.size)
        assertEquals(DeviceActionType.OPEN_APP, plan.actions.first().type)
        assertEquals("YouTube", plan.actions.first().target)

        val plain = PlanParser.parse("Hello! I am ISHA.")
        assertEquals("Hello! I am ISHA.", plain.reply)
        assertEquals(MemoryActionType.NONE, plain.memoryDirective.action)
    }

    @Test
    fun phoneControlActionsParseCorrectly() {
        val json = """
            {
              "reply": "Preparing your WhatsApp message.",
              "actions": [
                {"type":"GLOBAL_ACTION","target":"HOME","requiresConfirmation":false},
                {"type":"SCROLL","target":"DOWN","requiresConfirmation":false},
                {"type":"TYPE_TEXT","target":"Hello bhai","requiresConfirmation":false},
                {"type":"SEND_MESSAGE","recipient":"9876543210","message":"Ami aschi","channel":"WHATSAPP","requiresConfirmation":true,"reason":"Send WhatsApp message?"}
              ]
            }
        """.trimIndent()
        val plan = PlanParser.parse(json)
        assertEquals(4, plan.actions.size)
        assertEquals(DeviceActionType.GLOBAL_ACTION, plan.actions[0].type)
        assertEquals("HOME", plan.actions[0].target)
        assertEquals(DeviceActionType.SCROLL, plan.actions[1].type)
        assertEquals(DeviceActionType.TYPE_TEXT, plan.actions[2].type)
        assertEquals(DeviceActionType.SEND_MESSAGE, plan.actions[3].type)
        assertEquals("9876543210", plan.actions[3].recipient)
        assertEquals("Ami aschi", plan.actions[3].message)
        assertEquals("WHATSAPP", plan.actions[3].channel)
        assertTrue(plan.actions[3].requiresConfirmation)
    }
}
