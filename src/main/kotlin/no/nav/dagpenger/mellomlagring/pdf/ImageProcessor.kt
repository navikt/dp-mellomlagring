package no.nav.dagpenger.mellomlagring.pdf

import no.nav.dagpenger.io.Detect.isJpeg
import no.nav.dagpenger.io.Detect.isPdf
import no.nav.dagpenger.io.Detect.isPng
import no.nav.dagpenger.pdf.ImageConverter
import no.nav.dagpenger.pdf.ImageScaler
import no.nav.dagpenger.pdf.InvalidPDFDocument
import no.nav.dagpenger.pdf.PDFDocument
import no.nav.dagpenger.pdf.ValidPDFDocument
import java.awt.Dimension
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

internal object ImageProcessor {
    fun bundle(filer: List<ByteArray>): ByteArray {
        val dokumenter = mutableListOf<PDFDocument>()
        return try {
            filer.mapTo(dokumenter) { it.tilPdf() }
            PDFDocument.mergeAll(dokumenter).use { pdf ->
                ByteArrayOutputStream().use { os ->
                    pdf.save(os)
                    os.toByteArray()
                }
            }
        } finally {
            dokumenter.forEach { it.close() }
        }
    }

    private fun ByteArray.tilPdf(): PDFDocument =
        when {
            this.isJpeg() -> PDFDocument.load(scaleImage(this, "jpeg"))
            this.isPng() -> PDFDocument.load(scaleImage(this, "png"))
            this.isPdf() -> PDFDocument.load(this)
            else -> throw IllegalArgumentException("ukjent format")
        }.also {
            require(it is ValidPDFDocument) { "Ugyldig PDF: ${(it as InvalidPDFDocument).message()}" }
        }

    private fun scaleImage(
        it: ByteArray,
        format: String,
    ): ByteArray =
        ByteArrayOutputStream().use { os ->
            ImageIO.write(
                ImageScaler.scale(
                    it,
                    Dimension(1140, 1654),
                    ImageScaler.ScaleMode.SCALE_TO_FIT_INSIDE_BOX,
                ),
                format,
                os,
            )
            ImageConverter.toPDF(os.toByteArray())
        }
}
