package com.example.data.repository

import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GenerationConfig
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.local.RppDao
import com.example.data.local.RppEntity
import com.example.data.model.RppData
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.lang.Exception

class RppRepository(private val rppDao: RppDao) {

    val allRpps: Flow<List<RppEntity>> = rppDao.getAllRpps()

    suspend fun insertRpp(entity: RppEntity): Long = withContext(Dispatchers.IO) {
        rppDao.insertRpp(entity)
    }

    suspend fun getRppById(id: Int): RppEntity? = withContext(Dispatchers.IO) {
        rppDao.getRppById(id)
    }

    suspend fun deleteRppById(id: Int) = withContext(Dispatchers.IO) {
        rppDao.deleteRppById(id)
    }

    suspend fun generateRppWithAi(metadata: Map<String, String>): RppData = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw Exception("API Key Gemini belum dikonfigurasi. Silakan tambahkan kunci API melalui panel Secrets di AI Studio.")
        }

        val prompt = """
            Buatkan Rencana Pelaksanaan Pembelajaran (RPP) / Modul Ajar Pembelajaran Mendalam (Deep Learning) dengan kurikulum Insersi KBC (Kurikulum Cinta).
            
            Berikut adalah data masukan guru:
            - Nama Madrasah/Sekolah: ${metadata["namaMadrasah"]}
            - Nama Guru: ${metadata["namaGuru"]}
            - Mata Pelajaran: ${metadata["mataPelajaran"]}
            - Fase/Kelas/Semester: ${metadata["faseKelasSemester"]}
            - Alokasi Waktu: ${metadata["alokasiWaktu"]}
            - Tema Utama/Topik Pembelajaran: ${metadata["temaUtama"]}
            - Catatan Tambahan Guru (Materi/Dimensi): ${metadata["materiTambahan"] ?: "Tidak ada"}
            
            Silakan analisis data masukan di atas, lalu hasilkan detail materi, desain pembelajaran, pengalaman belajar, dan asesmen yang komprehensif, bermakna, dan siap pakai.
            
            Output HARUS dalam format JSON dengan struktur persis seperti berikut (jangan gunakan pembungkus markdown ```json atau teks lainnya, berikan HANYA raw string JSON saja):
            {
              "namaMadrasah": "${metadata["namaMadrasah"]}",
              "namaGuru": "${metadata["namaGuru"]}",
              "mataPelajaran": "${metadata["mataPelajaran"]}",
              "faseKelasSemester": "${metadata["faseKelasSemester"]}",
              "alokasiWaktu": "${metadata["alokasiWaktu"]}",
              "temaUtama": "${metadata["temaUtama"]}",
              "kesiapanPesertaDidik": "...",
              "materiPelajaran": "...",
              "dimensiProfilLulusan": "...",
              "temaKurikulumCinta": "...",
              "materiInsersiKurikulumCinta": "...",
              "capaianPembelajaran": "...",
              "topikKontekstual": "...",
              "lintasDisiplin": "...",
              "tujuanPembelajaran": "...",
              "modelPembelajaran": "...",
              "strategiPembelajaran": "...",
              "metodePembelajaran": "...",
              "kemitraanPembelajaran": "...",
              "lingkunganPembelajaran": "...",
              "pemanfaatanDigital": "...",
              "prinsipPembelajaran": "...",
              "kegiatanAwal": "...",
              "kegiatanIntiMemaham": "...",
              "kegiatanIntiMengaplikasi": "...",
              "kegiatanIntiMengevaluasi": "...",
              "kegiatanPenutup": "...",
              "pencapaianKarakter": "...",
              "asesmenAwal": "...",
              "asesmenProses": "...",
              "asesmenAkhir": "..."
            }
        """.trimIndent()

        val systemInstructionText = """
            Anda adalah RPP/Modul Ajar AI Generator yang sangat profesional untuk Madrasah / Kurikulum Merdeka yang menerapkan Pembelajaran Mendalam (Deep Learning) terintegrasi dengan Insersi Kurikulum Cinta (KBC).
            KBC menekankan pembentukan karakter kasih sayang, kepedulian sosial, beradab, dan gotong royong dalam harmoni.
            Pembelajaran mendalam berfokus pada 3 aspek pengalaman belajar yaitu: Memaham (kognitif mendalam), Mengaplikasi (praktik bermakna), dan Mengevaluasi (refleksi dan evaluasi kritis).
            Tugas Anda adalah mengisi setiap kolom dengan detail yang logis, lengkap, taktis, mendalam, dan menggunakan istilah pedagogi modern yang benar.
            Semua output harus berupa string JSON valid dalam Bahasa Indonesia. Jangan menambahkan teks pembuka atau penutup apa pun, mulailah langsung dengan tanda kurung kurawal '{' dan akhiri dengan '}'.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = systemInstructionText))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.4f
            )
        )

        val response = RetrofitClient.service.generateContent(apiKey, request)
        val rawJson = response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("Model tidak mengembalikan respon konten.")

        // Clean possible markdown backticks if AI fails to follow instructions
        val cleanJson = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        try {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            val adapter = moshi.adapter(RppData::class.java)
            adapter.fromJson(cleanJson) ?: throw Exception("JSON kosong.")
        } catch (e: Exception) {
            throw Exception("Gagal memproses struktur data RPP yang dihasilkan AI: ${e.localizedMessage}. Respon AI: $cleanJson")
        }
    }
}
