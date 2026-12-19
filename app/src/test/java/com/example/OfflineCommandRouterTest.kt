package com.example

import com.example.device.MusicCommand
import com.example.device.OfflineAction
import com.example.device.OfflineCommandRouter
import com.example.device.SystemPanel
import com.example.device.VolumeDirection
import com.example.games.ChessEngine
import com.example.games.ChessMove
import com.example.games.ChessPos
import com.example.games.PieceColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineCommandRouterTest {

    @Test
    fun `blocks financial records and banking prompts`() {
        val bank = OfflineCommandRouter.route("Save my bank account and routing number")
        val card = OfflineCommandRouter.route("Store my credit card 4111 2222 3333 4444")
        val crypto = OfflineCommandRouter.route("Here is my crypto wallet seed phrase")

        assertTrue(bank is OfflineAction.FinancialBlocked)
        assertTrue(card is OfflineAction.FinancialBlocked)
        assertTrue(crypto is OfflineAction.FinancialBlocked)
    }

    @Test
    fun `blocks and sanitizes derogatory language`() {
        val blocked = OfflineCommandRouter.route("You are an idiot")
        assertTrue(blocked is OfflineAction.DerogatoryBlocked)
        val sanitized = OfflineCommandRouter.sanitizeOutputRespect("Don't be stupid today")
        assertTrue(!sanitized.contains("stupid", ignoreCase = true))
    }

    @Test
    fun `routes sos music video memory and games locally`() {
        assertEquals(OfflineAction.TriggerEmergencySos, OfflineCommandRouter.route("Send my live location SOS"))
        assertEquals(
            OfflineAction.ControlMusic(MusicCommand.PLAY_AMBIENT),
            OfflineCommandRouter.route("Play focus music")
        )
        assertEquals(
            OfflineAction.ControlMusic(MusicCommand.STOP),
            OfflineCommandRouter.route("Stop music")
        )
        assertEquals(OfflineAction.CleanAppCache, OfflineCommandRouter.route("Clean storage cache"))
        assertEquals(OfflineAction.OpenGames("chess"), OfflineCommandRouter.route("Play chess"))
        assertTrue(OfflineCommandRouter.route("Remember my brand is Kairo Studio") is OfflineAction.SaveMemory)
        assertEquals(OfflineAction.ListMemories, OfflineCommandRouter.route("What do you remember"))
        assertEquals(OfflineAction.OpenMessages, OfflineCommandRouter.route("Open messages"))
    }

    @Test
    fun `routes offline device commands locally`() {
        assertEquals(OfflineAction.SetFlashlight(true), OfflineCommandRouter.route("Turn on flashlight"))
        assertEquals(OfflineAction.SetFlashlight(false), OfflineCommandRouter.route("Turn off torch"))
        assertEquals(
            OfflineAction.AdjustVolume(VolumeDirection.SET_PERCENT, 40),
            OfflineCommandRouter.route("Set volume to 40%")
        )
        assertEquals(OfflineAction.QueryBattery, OfflineCommandRouter.route("What is my battery level?"))
        assertEquals(OfflineAction.OpenSystemPanel(SystemPanel.WIFI), OfflineCommandRouter.route("Open Wi-Fi settings"))
        assertEquals(OfflineAction.OpenVisionEye, OfflineCommandRouter.route("Be my eyes and describe my surroundings"))
    }

    @Test
    fun `evaluates offline math timers and conversions`() {
        val timer = OfflineCommandRouter.route("Set a 5 minute timer")
        assertTrue(timer is OfflineAction.StartTimer)
        assertEquals(300, (timer as OfflineAction.StartTimer).durationSeconds)

        val percent = OfflineCommandRouter.route("15% of 200")
        assertTrue(percent is OfflineAction.RespondOnly)
        assertTrue((percent as OfflineAction.RespondOnly).reply.contains("30"))

        val convert = OfflineCommandRouter.route("10 miles to km")
        assertTrue(convert is OfflineAction.RespondOnly)
        assertTrue((convert as OfflineAction.RespondOnly).reply.contains("16.09"))
    }

    @Test
    fun `chess engine plays legal opening and ai response`() {
        val initial = ChessEngine.initialState()
        val afterWhite = ChessEngine.makeMove(
            initial,
            ChessMove(ChessPos.fromAlgebraic("e2")!!, ChessPos.fromAlgebraic("e4")!!)
        )
        assertEquals(PieceColor.BLACK, afterWhite.turn)
        val aiMove = ChessEngine.pickBestMoveForBlack(afterWhite)
        assertNotNull(aiMove)
        val afterBlack = ChessEngine.makeMove(afterWhite, aiMove!!)
        assertEquals(PieceColor.WHITE, afterBlack.turn)
    }

    @Test
    fun `routes complex business and security reasoning to Gemini AI`() {
        val action = OfflineCommandRouter.route("Help me build an online service business and pricing plan")
        assertEquals(OfflineAction.RequiresCloudAi, action)
    }

    @Test
    fun `routes tasks reminders live explore picture and voice lock commands`() {
        assertEquals(OfflineAction.TakePicture, OfflineCommandRouter.route("Take a picture"))
        assertEquals(OfflineAction.FindJobs("cybersecurity"), OfflineCommandRouter.route("Find jobs in cybersecurity"))
        assertEquals(OfflineAction.LearnTopic("quantum computing"), OfflineCommandRouter.route("Learn about quantum computing"))
        assertEquals(
            OfflineAction.FetchNews("crypto", cryptoReadOnly = true),
            OfflineCommandRouter.route("Crypto news")
        )
        assertEquals(
            OfflineAction.FetchNews("technology", cryptoReadOnly = false),
            OfflineCommandRouter.route("Tech news")
        )

        val task = OfflineCommandRouter.route("Create task Finish pitch deck")
        assertEquals(OfflineAction.CreateTask("Finish pitch deck"), task)

        val reminder = OfflineCommandRouter.route("Remind me in 20 minutes to check deployment")
        assertTrue(reminder is OfflineAction.CreateReminder)
        assertEquals(20, (reminder as OfflineAction.CreateReminder).delayMinutes)
        assertEquals("check deployment", reminder.title)

        assertEquals(OfflineAction.ListTasks, OfflineCommandRouter.route("My tasks"))
        assertEquals(OfflineAction.LockKairo, OfflineCommandRouter.route("Lock kairo"))
        assertEquals(
            OfflineAction.VoiceUnlockAttempt("kairo alpha"),
            OfflineCommandRouter.route("Unlock kairo kairo alpha")
        )
    }

    @Test
    fun `routes bible healthcare studio verify notifications and battery saver`() {
        assertEquals(
            OfflineAction.ReadBible("Psalm 23", "kjv"),
            OfflineCommandRouter.route("Read bible Psalm 23 KJV")
        )
        assertEquals(OfflineAction.OpenHealthCare, OfflineCommandRouter.route("Open health care"))
        assertEquals(
            OfflineAction.OpenGraphicStudio("modern coffee shop logo"),
            OfflineCommandRouter.route("Graphic design modern coffee shop logo")
        )
        assertEquals(
            OfflineAction.OpenWebsiteStudio("portfolio for a cyber consultant"),
            OfflineCommandRouter.route("Build website portfolio for a cyber consultant")
        )
        assertEquals(
            OfflineAction.VerifyClaim("sunflower seeds contain magnesium"),
            OfflineCommandRouter.route("Verify sunflower seeds contain magnesium")
        )
        assertEquals(
            OfflineAction.SendPreferenceNotification,
            OfflineCommandRouter.route("Send news alert")
        )
        assertEquals(
            OfflineAction.SetBatterySaver(true),
            OfflineCommandRouter.route("Enable battery saver")
        )
        assertEquals(
            OfflineAction.SetBatterySaver(false),
            OfflineCommandRouter.route("Turn off battery saver")
        )
    }

    @Test
    fun `routes accents device settings and social media confirmation commands`() {
        assertEquals(
            OfflineAction.SwitchAccent("en_ng", "Nigerian English"),
            OfflineCommandRouter.route("Switch to Nigerian accent")
        )
        assertEquals(
            OfflineAction.SwitchAccent("pcm_ng", "Nigerian Pidgin"),
            OfflineCommandRouter.route("Speak in Nigerian pidgin")
        )
        assertEquals(
            OfflineAction.SwitchAccent("en_gb", "British English (UK)"),
            OfflineCommandRouter.route("Use British accent")
        )
        assertEquals(
            OfflineAction.OpenSystemPanel(SystemPanel.MAIN_SETTINGS),
            OfflineCommandRouter.route("Open device settings")
        )
        assertEquals(
            OfflineAction.OpenSystemPanel(SystemPanel.ACCESSIBILITY),
            OfflineCommandRouter.route("Open accessibility settings")
        )
        assertEquals(
            OfflineAction.OpenSystemPanel(SystemPanel.TTS_SETTINGS),
            OfflineCommandRouter.route("Open TTS settings")
        )
        assertEquals(
            OfflineAction.OpenSystemPanel(SystemPanel.APP_PERMISSIONS),
            OfflineCommandRouter.route("Open app permissions")
        )

        val postDraft = OfflineCommandRouter.route("Post on LinkedIn: Launching Kairo 2.0 today")
        assertEquals(
            OfflineAction.SocialMediaDraft(
                platform = "LinkedIn",
                isDirectMessage = false,
                recipient = "",
                content = "Launching Kairo 2.0 today"
            ),
            postDraft
        )
        val dmDraft = OfflineCommandRouter.route("Send DM on Instagram: Thanks for reaching out!")
        assertEquals(
            OfflineAction.SocialMediaDraft(
                platform = "Instagram",
                isDirectMessage = true,
                recipient = "",
                content = "Thanks for reaching out!"
            ),
            dmDraft
        )
        assertEquals(
            OfflineAction.ConfirmPendingSocialAction,
            OfflineCommandRouter.route("Confirm post")
        )
        assertEquals(
            OfflineAction.OpenSocialHub,
            OfflineCommandRouter.route("Social analytics")
        )
    }

    @Test
    fun `strips custom assistant wake name and parses recurring and medication alarms`() {
        assertEquals(
            OfflineAction.SetFlashlight(true),
            OfflineCommandRouter.route("Hey Jarvis, turn on flashlight", assistantName = "Jarvis")
        )
        assertEquals(
            OfflineAction.QueryBattery,
            OfflineCommandRouter.route("Nova: what is my battery level?", assistantName = "Nova")
        )

        val dailyWake = OfflineCommandRouter.route("Set an alarm for 7:30 am daily")
        assertTrue(dailyWake is OfflineAction.CreateAlarm)
        val alarm1 = dailyWake as OfflineAction.CreateAlarm
        assertEquals(7, alarm1.hour)
        assertEquals(30, alarm1.minute)
        assertEquals("DAILY", alarm1.recurringRule)
        assertEquals("Wake-Up", alarm1.category)

        val medAlarm = OfflineCommandRouter.route("Set medication alarm at 9:15 pm weekdays")
        assertTrue(medAlarm is OfflineAction.CreateAlarm)
        val alarm2 = medAlarm as OfflineAction.CreateAlarm
        assertEquals(21, alarm2.hour)
        assertEquals(15, alarm2.minute)
        assertEquals("WEEKDAYS", alarm2.recurringRule)
        assertEquals("Medication", alarm2.category)
    }
}
