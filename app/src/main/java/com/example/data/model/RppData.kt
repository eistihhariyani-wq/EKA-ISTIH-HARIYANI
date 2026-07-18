package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RppData(
    val namaMadrasah: String = "",
    val namaGuru: String = "",
    val mataPelajaran: String = "",
    val faseKelasSemester: String = "",
    val alokasiWaktu: String = "",
    val temaUtama: String = "",
    
    // A. Identifikasi
    val kesiapanPesertaDidik: String = "",
    val materiPelajaran: String = "",
    val dimensiProfilLulusan: String = "",
    val temaKurikulumCinta: String = "",
    val materiInsersiKurikulumCinta: String = "",
    
    // B. Desain Pembelajaran
    val capaianPembelajaran: String = "",
    val topikKontekstual: String = "",
    val lintasDisiplin: String = "",
    val tujuanPembelajaran: String = "",
    val modelPembelajaran: String = "",
    val strategiPembelajaran: String = "",
    val metodePembelajaran: String = "",
    val kemitraanPembelajaran: String = "",
    val lingkunganPembelajaran: String = "",
    val pemanfaatanDigital: String = "",
    
    // C. Pengalaman Belajar
    val prinsipPembelajaran: String = "", // berkesadaran, bermakna, menggembirakan
    val kegiatanAwal: String = "",
    val kegiatanIntiMemaham: String = "",
    val kegiatanIntiMengaplikasi: String = "",
    val kegiatanIntiMengevaluasi: String = "",
    val kegiatanPenutup: String = "",
    val pencapaianKarakter: String = "",
    
    // D. Asesmen
    val asesmenAwal: String = "",
    val asesmenProses: String = "",
    val asesmenAkhir: String = ""
)
