package com.innout.app

import com.innout.app.data.BuiltInCategory
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.PaymentMethod
import com.innout.app.data.TransactionType
import com.innout.app.smart.TransactionTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionTextParserTest {

    private val catalog = CategoryCatalog(CategoryCatalog.initialState())

    @Test
    fun parsesDebitUpiNotificationAndSkipsOtp() {
        val parsed = TransactionTextParser.parseNotificationOrSms(
            text = "Rs. 345.50 debited from A/c XX1234 at Swiggy on 26-11-26.",
            catalog = catalog,
        )
        assertNotNull(parsed)
        assertEquals(345.50, parsed!!.amount, 0.001)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals("Swiggy", parsed.title)
        assertEquals(BuiltInCategory.EATING_OUT.categoryId, parsed.categoryId)

        val otp = TransactionTextParser.parseNotificationOrSms(
            text = "123456 is your OTP for Rs. 500 transaction. Do not share.",
            catalog = catalog,
        )
        assertNull(otp)
    }

    @Test
    fun parsesSalaryCreditSms() {
        val parsed = TransactionTextParser.parseNotificationOrSms(
            text = "INR 50,000.00 credited to your account from Acme Corp.",
            catalog = catalog,
        )
        assertNotNull(parsed)
        assertEquals(50000.0, parsed!!.amount, 0.001)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals("Acme Corp", parsed.title)
    }

    @Test
    fun parsesVoiceEntry() {
        val expense = TransactionTextParser.parseVoiceOrSharedText(
            text = "spent 250 on Swiggy",
            catalog = catalog,
        )
        assertNotNull(expense)
        assertEquals(250.0, expense!!.amount, 0.001)
        assertEquals(TransactionType.EXPENSE, expense.type)
        assertEquals(BuiltInCategory.EATING_OUT.categoryId, expense.categoryId)

        val income = TransactionTextParser.parseVoiceOrSharedText(
            text = "received 5000 salary",
            catalog = catalog,
        )
        assertNotNull(income)
        assertEquals(5000.0, income!!.amount, 0.001)
        assertEquals(TransactionType.INCOME, income.type)
    }

    @Test
    fun parsesReceiptTotalAndMerchant() {
        val receipt = """
            Fresh Mart Supermarket
            12 Main Road
            Milk 45.00
            Bread 40.00
            Subtotal 85.00
            Grand Total Rs. 92.50
        """.trimIndent()
        val parsed = TransactionTextParser.parseReceiptText(receipt, catalog = catalog)
        assertNotNull(parsed)
        assertEquals(92.50, parsed!!.amount, 0.001)
        assertEquals("Fresh Mart Supermarket", parsed.title)
        assertEquals(BuiltInCategory.FOOD.categoryId, parsed.categoryId)
    }

    @Test
    fun detectsExplicitDebitAndCreditCardSms() {
        val credit = TransactionTextParser.parseNotificationOrSms(
            text = "Spent Rs. 1,250.00 on HDFC Credit Card XX8841 at Amazon. Avl limit Rs. 45,000.",
            catalog = catalog,
        )
        assertNotNull(credit)
        assertEquals(PaymentMethod.CREDIT_CARD, credit!!.paymentMethod)
        assertEquals("8841", credit.cardLast4)
        assertEquals("card:8841", credit.cardRuleKey)

        val debit = TransactionTextParser.parseNotificationOrSms(
            text = "Rs. 450 debited using Debit Card XX3310 at Shell Petrol.",
            catalog = catalog,
        )
        assertNotNull(debit)
        assertEquals(PaymentMethod.DEBIT_CARD, debit!!.paymentMethod)
        assertEquals("3310", debit.cardLast4)
    }

    @Test
    fun unknownCardReturnsNullUntilLearned() {
        val sms = "$42.80 debited from a/c ..4417 at Blue Bottle Coffee on 05-Dec."
        val initial = TransactionTextParser.parseNotificationOrSms(
            text = sms,
            sender = "Chase",
            catalog = catalog,
        )
        assertNotNull(initial)
        assertNull(initial!!.paymentMethod)
        assertEquals("4417", initial.cardLast4)
        assertEquals("card:4417", initial.cardRuleKey)

        val afterLearning = TransactionTextParser.parseNotificationOrSms(
            text = sms,
            sender = "Chase",
            learnedPaymentRules = mapOf("card:4417" to PaymentMethod.CREDIT_CARD.key),
            catalog = catalog,
        )
        assertNotNull(afterLearning)
        assertEquals(PaymentMethod.CREDIT_CARD, afterLearning!!.paymentMethod)
    }
}
