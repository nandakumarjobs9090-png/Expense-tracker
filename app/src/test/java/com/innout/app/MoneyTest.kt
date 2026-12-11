package com.innout.app

import com.innout.app.util.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MoneyTest {

    @Test
    fun formatUsesCommasAndTwoDecimals() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("$1,234.50", Money.format(1234.5, "USD"))
            assertEquals("$42.00", Money.format(42.0, "USD"))
            val styled = Money.formatStyled(1234.5, "USD")
            assertEquals("$1,234.50", styled.text)
            assertTrue(styled.spanStyles.isNotEmpty())
        } finally {
            Locale.setDefault(original)
        }
    }
}
