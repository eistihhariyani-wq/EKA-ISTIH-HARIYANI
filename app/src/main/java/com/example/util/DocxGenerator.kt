package com.example.util

import android.content.Context
import com.example.data.model.RppData
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object DocxGenerator {

    private fun escapeXml(text: String?): String {
        if (text == null) return ""
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun formatContentToXml(content: String): String {
        val lines = content.split("\n")
        val sb = StringBuilder()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isNotEmpty()) {
                sb.append("<w:p>")
                // Check if it's a list item (bullet or dash) to style it
                if (trimmed.startsWith("-") || trimmed.startsWith("*") || trimmed.startsWith("•")) {
                    val listText = trimmed.substring(1).trim()
                    sb.append("<w:pPr><w:ind w:left=\"280\" w:hanging=\"140\"/></w:pPr>")
                    sb.append("<w:r><w:t>• </w:t></w:r>")
                    sb.append("<w:r><w:t>${escapeXml(listText)}</w:t></w:r>")
                } else {
                    sb.append("<w:r><w:t>${escapeXml(trimmed)}</w:t></w:r>")
                }
                sb.append("</w:p>")
            }
        }
        if (sb.isEmpty()) {
            sb.append("<w:p><w:r><w:t/></w:r></w:p>")
        }
        return sb.toString()
    }

    private fun buildCellXml(text: String, widthDxa: Int, isBold: Boolean = false, isCentered: Boolean = false, isRight: Boolean = false, isRichContent: Boolean = false): String {
        val paragraphs = if (isRichContent) {
            formatContentToXml(text)
        } else {
            val escapedText = escapeXml(text)
            val alignment = when {
                isCentered -> "<w:pPr><w:jc w:val=\"center\"/></w:pPr>"
                isRight -> "<w:pPr><w:jc w:val=\"right\"/></w:pPr>"
                else -> ""
            }
            val boldStyle = if (isBold) "<w:rPr><w:b/></w:rPr>" else ""
            "<w:p>$alignment<w:r>$boldStyle<w:t>$escapedText</w:t></w:r></w:p>"
        }

        return """
            <w:tc>
                <w:tcPr>
                    <w:tcW w:w="$widthDxa" w:type="dxa"/>
                    <w:vAlign w:val="top"/>
                </w:tcPr>
                $paragraphs
            </w:tc>
        """.trimIndent()
    }

    private fun buildRowXml(col1: String, col2: String, col3: String, col4: String, isHeaderRow: Boolean = false): String {
        val col1Width = 500
        val col2Width = 500
        val col3Width = 4500
        val col4Width = 5500

        val c1 = buildCellXml(col1, col1Width, isBold = isHeaderRow, isCentered = true)
        val c2 = buildCellXml(col2, col2Width, isBold = isHeaderRow, isCentered = isHeaderRow)
        val c3 = buildCellXml(col3, col3Width, isBold = isHeaderRow)
        val c4 = buildCellXml(col4, col4Width, isBold = false, isRichContent = !isHeaderRow)

        return """
            <w:tr>
                $c1
                $c2
                $c3
                $c4
            </w:tr>
        """.trimIndent()
    }

    @Throws(IOException::class)
    fun generateDocx(rpp: RppData, outputFile: File) {
        val zipOutputStream = ZipOutputStream(FileOutputStream(outputFile))

        // 1. [Content_Types].xml
        val contentTypesXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/markup-compatibility/2006" xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                <Default Extension="xml" ContentType="application/xml"/>
                <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()
        zipOutputStream.putNextEntry(ZipEntry("[Content_Types].xml"))
        zipOutputStream.write(contentTypesXml.toByteArray())
        zipOutputStream.closeEntry()

        // 2. _rels/.rels
        val relsXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()
        zipOutputStream.putNextEntry(ZipEntry("_rels/.rels"))
        zipOutputStream.write(relsXml.toByteArray())
        zipOutputStream.closeEntry()

        // 3. word/document.xml
        val docXmlBuilder = StringBuilder()
        docXmlBuilder.append("""
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                <w:body>
                    <!-- TITLE SECTION -->
                    <w:p>
                        <w:pPr>
                            <w:jc w:val="center"/>
                        </w:pPr>
                        <w:r>
                            <w:rPr>
                                <w:b/>
                                <w:sz w:val="28"/>
                            </w:rPr>
                            <w:t>RPP/MODUL AJAR</w:t>
                        </w:r>
                    </w:p>
                    <w:p>
                        <w:pPr>
                            <w:jc w:val="center"/>
                        </w:pPr>
                        <w:r>
                            <w:rPr>
                                <w:b/>
                                <w:sz w:val="28"/>
                            </w:rPr>
                            <w:t>PEMBELAJARAN MENDALAM INSERSI KBC</w:t>
                        </w:r>
                    </w:p>
                    <w:p><w:r><w:t/></w:r></w:p>

                    <!-- METADATA INFORMATION -->
                    <w:p>
                        <w:r><w:rPr><w:b/></w:rPr><w:t>Nama Madrasah/Sekolah : </w:t></w:r>
                        <w:r><w:t>${escapeXml(rpp.namaMadrasah)}</w:t></w:r>
                    </w:p>
                    <w:p>
                        <w:r><w:rPr><w:b/></w:rPr><w:t>Nama Guru : </w:t></w:r>
                        <w:r><w:t>${escapeXml(rpp.namaGuru)}</w:t></w:r>
                    </w:p>
                    <w:p>
                        <w:r><w:rPr><w:b/></w:rPr><w:t>Mata Pelajaran : </w:t></w:r>
                        <w:r><w:t>${escapeXml(rpp.mataPelajaran)}</w:t></w:r>
                    </w:p>
                    <w:p>
                        <w:r><w:rPr><w:b/></w:rPr><w:t>Fase/Kelas/Semester : </w:t></w:r>
                        <w:r><w:t>${escapeXml(rpp.faseKelasSemester)}</w:t></w:r>
                    </w:p>
                    <w:p>
                        <w:r><w:rPr><w:b/></w:rPr><w:t>Alokasi Waktu : </w:t></w:r>
                        <w:r><w:t>${escapeXml(rpp.alokasiWaktu)}</w:t></w:r>
                    </w:p>
                    <w:p>
                        <w:r><w:rPr><w:b/></w:rPr><w:t>Tema Utama/Topik : </w:t></w:r>
                        <w:r><w:t>${escapeXml(rpp.temaUtama)}</w:t></w:r>
                    </w:p>
                    <w:p><w:r><w:t/></w:r></w:p>

                    <!-- TABLE CONTENT -->
                    <w:tbl>
                        <w:tblPr>
                            <w:tblBorders>
                                <w:top w:val="single" w:sz="4" w:space="0" w:color="000000"/>
                                <w:left w:val="single" w:sz="4" w:space="0" w:color="000000"/>
                                <w:bottom w:val="single" w:sz="4" w:space="0" w:color="000000"/>
                                <w:right w:val="single" w:sz="4" w:space="0" w:color="000000"/>
                                <w:insideH w:val="single" w:sz="4" w:space="0" w:color="000000"/>
                                <w:insideV w:val="single" w:sz="4" w:space="0" w:color="000000"/>
                            </w:tblBorders>
                            <w:tblLayout w:type="fixed"/>
                        </w:tblPr>
        """.trimIndent())

        // Section A: IDENTIFIKASI
        docXmlBuilder.append(buildRowXml("A", "IDENTIFIKASI:", "", "", isHeaderRow = true))
        docXmlBuilder.append(buildRowXml("", "1", "Mengidentifikasi Kesiapan Peserta Didik", rpp.kesiapanPesertaDidik))
        docXmlBuilder.append(buildRowXml("", "2", "Materi Pelajaran", rpp.materiPelajaran))
        docXmlBuilder.append(buildRowXml("", "3", "Menentukan Dimensi Profil Lulusan", rpp.dimensiProfilLulusan))
        docXmlBuilder.append(buildRowXml("", "4", "Tema Kurikulum Cinta", rpp.temaKurikulumCinta))
        docXmlBuilder.append(buildRowXml("", "5", "Materi Insersi Kurikulum Cinta", rpp.materiInsersiKurikulumCinta))

        // Section B: DESAIN PEMBELAJARAN
        docXmlBuilder.append(buildRowXml("B", "DESAIN PEMBELAJARAN:", "", "", isHeaderRow = true))
        docXmlBuilder.append(buildRowXml("", "1", "Menentukan capaian pembelajaran", rpp.capaianPembelajaran))
        docXmlBuilder.append(buildRowXml("", "2", "Menentukan topik pembelajaran yang kontekstual dan relevan", rpp.topikKontekstual))
        docXmlBuilder.append(buildRowXml("", "3", "Lintas Disiplin Ilmu Yang Relevan Dengan Materi Pelajaran", rpp.lintasDisiplin))
        docXmlBuilder.append(buildRowXml("", "4", "Menentukan Tujuan Pembelajaran", rpp.tujuanPembelajaran))
        docXmlBuilder.append(buildRowXml("", "5", "Menentukan kerangka pembelajaran", ""))
        docXmlBuilder.append(buildRowXml("", " ", "a. Menentukan Model Pembelajaran", rpp.modelPembelajaran))
        docXmlBuilder.append(buildRowXml("", " ", "b. Menentukan Strategi Pembelajaran", rpp.strategiPembelajaran))
        docXmlBuilder.append(buildRowXml("", " ", "c. Menentukan Metode Pembelajaran", rpp.metodePembelajaran))
        docXmlBuilder.append(buildRowXml("", " ", "d. Menentukan Kemitraan Pembelajaran", rpp.kemitraanPembelajaran))
        docXmlBuilder.append(buildRowXml("", " ", "e. Menentukan Lingkungan Pembelajaran", rpp.lingkunganPembelajaran))
        docXmlBuilder.append(buildRowXml("", " ", "f. Menentukan Pemanfaatan Digital", rpp.pemanfaatanDigital))

        // Section C: PENGALAMAN BELAJAR
        docXmlBuilder.append(buildRowXml("C", "PENGALAMAN BELAJAR:", "", "", isHeaderRow = true))
        docXmlBuilder.append(buildRowXml("", "1", "Merancang pembelajaran dengan prinsip berkesadaran, bermakna, dan menggembirakan", rpp.prinsipPembelajaran))
        docXmlBuilder.append(buildRowXml("", "2", "Merancang tahapan pembelajaran dengan langkah-langkah sebagai berikut:", ""))
        docXmlBuilder.append(buildRowXml("", " ", "Kegiatan awal", rpp.kegiatanAwal))
        docXmlBuilder.append(buildRowXml("", " ", "Kegiatan inti: Memaham", rpp.kegiatanIntiMemaham))
        docXmlBuilder.append(buildRowXml("", " ", "Kegiatan inti: Mengaplikasi", rpp.kegiatanIntiMengaplikasi))
        docXmlBuilder.append(buildRowXml("", " ", "Kegiatan inti: mengevaluasi", rpp.kegiatanIntiMengevaluasi))
        docXmlBuilder.append(buildRowXml("", " ", "Penutup: mendeskripsikan pengalaman belajar memahami, mengaplikasi, dan merefleksi", rpp.kegiatanPenutup))
        docXmlBuilder.append(buildRowXml("", "4", "Mencerminkan Pencapaian Karakter Dimensi Profil Lulusan dan Tema - Insersi Materi Kurikulum Cinta", rpp.pencapaianKarakter))

        // Section D: ASESMEN
        docXmlBuilder.append(buildRowXml("D", "ASESMEN:", "", "", isHeaderRow = true))
        docXmlBuilder.append(buildRowXml("", "A", "Asesmen pada awal pembelajaran", rpp.asesmenAwal))
        docXmlBuilder.append(buildRowXml("", "B", "Asesmen pada proses pembelajaran", rpp.asesmenProses))
        docXmlBuilder.append(buildRowXml("", "C", "Asesmen pada akhir pembelajaran", rpp.asesmenAkhir))

        docXmlBuilder.append("""
                    </w:tbl>
                    <w:p><w:r><w:t/></w:r></w:p>
                </w:body>
            </w:document>
        """.trimIndent())

        zipOutputStream.putNextEntry(ZipEntry("word/document.xml"))
        zipOutputStream.write(docXmlBuilder.toString().toByteArray())
        zipOutputStream.closeEntry()

        zipOutputStream.close()
    }
}
