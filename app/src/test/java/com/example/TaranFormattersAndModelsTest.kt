package com.example

import com.example.data.model.ApiException
import com.example.data.model.Formatters
import com.example.data.model.PARTNER_DOCUMENT_MAX_BYTES
import com.example.data.model.PartnerAction
import com.example.data.model.PartnerDocumentInfo
import com.example.data.model.PartnerProfileData
import com.example.data.model.isPartnerActive
import com.example.data.model.partnerActionsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaranFormattersAndModelsTest {
    @Test
    fun formatRupiahFormatsIndonesianThousands() {
        assertEquals("Rp100.000", Formatters.formatRupiah(100_000))
        assertEquals("Rp0", Formatters.formatRupiah(0))
    }

    @Test
    fun maskNikKeepsOnlyLastFourDigits() {
        assertEquals("************8821", Formatters.maskNik("1219012345678821"))
    }

    @Test
    fun validateDocumentRejectsPdfForFacePhotoAndOversizedFiles() {
        assertNotNull(Formatters.validateDocument("FACE_PHOTO", "selfie.pdf", 1024))
        assertNull(Formatters.validateDocument("FACE_PHOTO", "selfie.jpg", 1024))
        assertNull(Formatters.validateDocument("SIP", "sip.pdf", 2048))
        assertNotNull(Formatters.validateDocument("SIP", "sip.pdf", PARTNER_DOCUMENT_MAX_BYTES + 1))
    }

    @Test
    fun partnerActionsMatchStateMachine() {
        assertEquals(listOf(PartnerAction.ACCEPT, PartnerAction.DECLINE), partnerActionsFor("OFFERED"))
        assertEquals(listOf(PartnerAction.START), partnerActionsFor("CONFIRMED"))
        assertEquals(listOf(PartnerAction.COMPLETE), partnerActionsFor("IN_PROGRESS"))
        assertTrue(partnerActionsFor("COMPLETED").isEmpty())
    }

    @Test
    fun partnerProfileCompletenessAndEditability() {
        val draft = PartnerProfileData(
            verificationStatus = "DRAFT",
            nikMasked = "************1234",
            sipNumber = "SIP-01",
            sipIssuer = "Dinkes",
            sipExpiresOn = "2028-01-01",
            practiceArea = "Sei Suka",
            documents = listOf(
                PartnerDocumentInfo("SIP"),
                PartnerDocumentInfo("STR"),
                PartnerDocumentInfo("IDENTITY"),
                PartnerDocumentInfo("FACE_PHOTO")
            )
        )
        assertTrue(draft.editable)
        assertTrue(draft.readyToSubmit)
        assertFalse(isPartnerActive(draft.verificationStatus))

        val approved = draft.copy(verificationStatus = "APPROVED")
        assertFalse(approved.editable)
        assertFalse(isPartnerActive(approved.verificationStatus))

        val active = draft.copy(verificationStatus = "ACTIVE")
        assertTrue(isPartnerActive(active.verificationStatus))
    }

    @Test
    fun apiExceptionMapsIndonesianMessages() {
        val ex = ApiException(409, "Conflict", code = "ACTIVE_BOOKINGS")
        assertTrue(ex.displayMessage.contains("pesanan aktif"))
    }
}
