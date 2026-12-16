package com.emy.botserver

import com.emy.botserver.core.BotInput
import com.emy.botserver.core.BotValidator
import com.emy.botserver.database.BotType
import org.junit.Assert.*
import org.junit.Test

class BotValidatorTest {
    private val goodToken = "123456789:" + "A".repeat(35)
    private fun input(
        name: String = "Bot", type: BotType = BotType.TELEGRAM, token: String = goodToken,
        phone: String = "", retries: String = "3", delay: String = "10",
    ) = BotInput(0, name, type, token, phone, true, retries, delay)

    @Test fun validTelegram() = assertTrue(BotValidator.validate(input(), false).isEmpty())
    @Test fun blankName() = assertTrue(BotValidator.F_NAME in BotValidator.validate(input(name = " "), false))
    @Test fun badTelegramToken() = assertTrue(BotValidator.F_TOKEN in BotValidator.validate(input(token = "abc"), false))
    @Test fun tokenRequiredOnCreate() = assertTrue(BotValidator.F_TOKEN in BotValidator.validate(input(token = ""), false))
    @Test fun tokenOptionalOnEdit() = assertTrue(BotValidator.validate(input(token = ""), true).isEmpty())
    @Test fun cloudNeedsPhoneId() {
        val e = BotValidator.validate(input(type = BotType.WHATSAPP_CLOUD, token = "x".repeat(30)), false)
        assertTrue(BotValidator.F_PHONE in e)
        assertTrue(BotValidator.validate(input(type = BotType.WHATSAPP_CLOUD, token = "x".repeat(30), phone = "1234567890"), false).isEmpty())
    }
    @Test fun webNeedsNoToken() = assertTrue(BotValidator.validate(input(type = BotType.WHATSAPP_WEB, token = ""), false).isEmpty())
    @Test fun retryBounds() {
        assertTrue(BotValidator.F_RETRIES in BotValidator.validate(input(retries = "11"), false))
        assertTrue(BotValidator.F_DELAY in BotValidator.validate(input(delay = "1"), false))
    }
}
