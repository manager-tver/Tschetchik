package com.tohavpn.tschetchik.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingValidatorTest {

    @Test
    fun `normal increase is ok`() {
        val result = ReadingValidator.validate("123", previousValue = 100.0)
        assertEquals(ReadingValidation.Ok(123.0), result)
    }

    @Test
    fun `equal to previous is allowed`() {
        val result = ReadingValidator.validate("100", previousValue = 100.0)
        assertEquals(ReadingValidation.Ok(100.0), result)
    }

    @Test
    fun `lower than previous is a warning, not an error`() {
        val result = ReadingValidator.validate("99", previousValue = 100.0)
        assertTrue(result is ReadingValidation.Warning)
        assertTrue((result as ReadingValidation.Warning).value == 99.0)
        assertTrue(result.message.contains("меньше предыдущего"))
    }

    @Test
    fun `higher than the next month is a warning when fixing history`() {
        val result = ReadingValidator.validate(
            rawText = "150",
            previousValue = 100.0,
            nextValue = 140.0,
        )
        assertTrue(result is ReadingValidation.Warning)
    }

    @Test
    fun `empty input is an error`() {
        assertTrue(ReadingValidator.validate("", null) is ReadingValidation.Error)
        assertTrue(ReadingValidator.validate("   ", null) is ReadingValidation.Error)
    }

    @Test
    fun `non numeric input is an error`() {
        assertTrue(ReadingValidator.validate("abc", null) is ReadingValidation.Error)
    }

    @Test
    fun `negative input is an error`() {
        assertTrue(ReadingValidator.validate("-5", null) is ReadingValidation.Error)
    }

    @Test
    fun `comma and dot decimals and spaces are accepted`() {
        assertEquals(ReadingValidation.Ok(1234.5), ReadingValidator.validate("1234,5", 1000.0))
        assertEquals(ReadingValidation.Ok(1234.5), ReadingValidator.validate("1234.5", 1000.0))
        assertEquals(ReadingValidation.Ok(1234.5), ReadingValidator.validate("1 234,5", 1000.0))
        assertEquals(1234.5, Formatters.parseReading("1\u00A0234,5")!!, 1e-9)
    }

    @Test
    fun `first ever reading has no previous value`() {
        assertEquals(ReadingValidation.Ok(42.0), ReadingValidator.validate("42", null))
    }

    @Test
    fun `parseReading returns null for garbage`() {
        assertNull(Formatters.parseReading(""))
        assertNull(Formatters.parseReading("12a"))
    }

    @Test
    fun `delta description in Russian`() {
        assertTrue(Formatters.deltaDescription(2.0, "м³").contains("больше"))
        assertTrue(Formatters.deltaDescription(-1.5, "кВт·ч").contains("меньше"))
        assertEquals("как в прошлом месяце", Formatters.deltaDescription(0.0, "м³"))
    }

    @Test
    fun `period and day labels`() {
        assertEquals("с 12 по 15 число", Formatters.periodLabel(12, 15))
        assertEquals("30-го числа", Formatters.periodLabel(30, 30))
        assertEquals("11-го числа", Formatters.dayOfMonthLabel(11))
    }
}
