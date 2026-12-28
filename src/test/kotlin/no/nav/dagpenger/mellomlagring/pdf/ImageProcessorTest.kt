package no.nav.dagpenger.mellomlagring.pdf

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import no.nav.dagpenger.mellomlagring.test.fileAsByteArray
import no.nav.dagpenger.pdf.PDFDocument
import org.junit.jupiter.api.Test
import java.io.File

internal class ImageProcessorTest {
    private val skrivTilFil = true

    @Test
    fun `Konverterer og slår sammen gyldige filer til én pdf`() {
        val bundle =
            ImageProcessor.bundle(
                listOf(
                    "/fisk1.jpg".fileAsByteArray(),
                    "/cloud.png".fileAsByteArray(),
                    "/Arbeidsforhold.pdf".fileAsByteArray(),
                    "/fisk2.jpg".fileAsByteArray(),
                ),
            )

        bundle.takeIf { skrivTilFil }?.let { File("build/tmp/bundle.pdf").writeBytes(it) }
        val sideIArbeidsforhold = PDFDocument.load("/Arbeidsforhold.pdf".fileAsByteArray()).use { it.numberOfPages() }
        PDFDocument.load(bundle).use { it.numberOfPages() shouldBe sideIArbeidsforhold + 3 }
    }

    @Test
    fun `Ukjent format gir IllegalArgumentException`() {
        shouldThrow<IllegalArgumentException> {
            ImageProcessor.bundle(listOf("/Arbeidsforhold.pdf".fileAsByteArray(), "/test.txt".fileAsByteArray()))
        }
    }

    @Test
    fun `For store vedlegg avvises før parsing`() {
        val pdf = "/Arbeidsforhold.pdf".fileAsByteArray()

        shouldThrow<IllegalArgumentException> {
            ImageProcessor.bundle(listOf(pdf, pdf), maksInputBytes = pdf.size.toLong())
        }.message shouldContain "for store"
        ImageProcessor.bundle(listOf(pdf, pdf), maksInputBytes = pdf.size * 2L).isNotEmpty() shouldBe true
    }

    @Test
    fun `Ødelagt pdf gir IllegalArgumentException`() {
        val ugyldigSidetre =
            "%PDF-1.4\n1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n2 0 obj\n[ 1 2 ]\nendobj\ntrailer\n<< /Root 1 0 R >>\n%%EOF"

        shouldThrow<IllegalArgumentException> {
            ImageProcessor.bundle(listOf("/Arbeidsforhold.pdf".fileAsByteArray(), ugyldigSidetre.toByteArray()))
        }.message shouldContain "Ugyldig PDF"
    }
}
