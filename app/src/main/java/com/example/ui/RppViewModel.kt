package com.example.ui

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.RppEntity
import com.example.data.model.RppData
import com.example.data.repository.RppRepository
import com.example.util.DocxGenerator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class RppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RppRepository
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = RppRepository(database.rppDao())
    }

    // List of all saved RPPs
    val savedRpps: StateFlow<List<RppEntity>> = repository.allRpps
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Form states
    var namaMadrasah = MutableStateFlow("Madrasah Ibtidaiyah Negeri 1")
    var namaGuru = MutableStateFlow("Budi Santoso, S.Pd.")
    var mataPelajaran = MutableStateFlow("Pendidikan Agama Islam")
    var faseKelasSemester = MutableStateFlow("Fase B / Kelas 4 / Semester 1")
    var alokasiWaktu = MutableStateFlow("2 x 35 Menit")
    var temaUtama = MutableStateFlow("Saling Menghargai dan Menghormati")
    var materiTambahan = MutableStateFlow("Fokus pada penerapan toleransi di kelas dan pembentukan karakter peduli sesama makhluk ciptaan Allah.")

    // Generation states
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _currentRpp = MutableStateFlow<RppData?>(null)
    val currentRpp: StateFlow<RppData?> = _currentRpp.asStateFlow()

    // Export status states
    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun resetError() {
        _errorMessage.value = null
    }

    fun resetExportStatus() {
        _exportStatus.value = null
    }

    fun selectRpp(rpp: RppData) {
        _currentRpp.value = rpp
        // Update form inputs to match selected RPP
        namaMadrasah.value = rpp.namaMadrasah
        namaGuru.value = rpp.namaGuru
        mataPelajaran.value = rpp.mataPelajaran
        faseKelasSemester.value = rpp.faseKelasSemester
        alokasiWaktu.value = rpp.alokasiWaktu
        temaUtama.value = rpp.temaUtama
    }

    fun generateRppWithAi() {
        viewModelScope.launch {
            _isGenerating.value = true
            _errorMessage.value = null
            _currentRpp.value = null

            val metadata = mapOf(
                "namaMadrasah" to namaMadrasah.value,
                "namaGuru" to namaGuru.value,
                "mataPelajaran" to mataPelajaran.value,
                "faseKelasSemester" to faseKelasSemester.value,
                "alokasiWaktu" to alokasiWaktu.value,
                "temaUtama" to temaUtama.value,
                "materiTambahan" to materiTambahan.value
            )

            try {
                val generated = repository.generateRppWithAi(metadata)
                _currentRpp.value = generated
                
                // Auto save to history
                saveRppToDatabase(generated)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Terjadi kesalahan yang tidak dikenal saat menghubungi AI."
            } finally {
                _isGenerating.value = false
            }
        }
    }

    private fun saveRppToDatabase(rpp: RppData) {
        viewModelScope.launch {
            try {
                val title = "${rpp.mataPelajaran} - ${rpp.temaUtama} (${rpp.faseKelasSemester})"
                val json = moshi.adapter(RppData::class.java).toJson(rpp)
                val entity = RppEntity(
                    title = title,
                    rppJson = json
                )
                repository.insertRpp(entity)
            } catch (e: Exception) {
                // Silently ignore or log
            }
        }
    }

    fun deleteRpp(id: Int) {
        viewModelScope.launch {
            repository.deleteRppById(id)
            if (_currentRpp.value != null) {
                // If the currently viewed RPP was deleted, clear it
                _currentRpp.value = null
            }
        }
    }

    fun exportToWord(context: Context, rpp: RppData) {
        viewModelScope.launch {
            _exportStatus.value = "Sedang mengekspor ke file Word..."
            try {
                val fileName = "RPP_${rpp.mataPelajaran.replace(" ", "_")}_${rpp.temaUtama.replace(" ", "_")}.docx"

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val resolver = context.contentResolver
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }

                    val uri: Uri? = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                    if (uri != null) {
                        resolver.openOutputStream(uri).use { outputStream ->
                            if (outputStream != null) {
                                val tempFile = File.createTempFile("temp_rpp", ".docx", context.cacheDir)
                                DocxGenerator.generateDocx(rpp, tempFile)
                                tempFile.inputStream().copyTo(outputStream)
                                tempFile.delete()
                                _exportStatus.value = "Berhasil disimpan ke Folder Downloads: $fileName"
                            } else {
                                throw Exception("Gagal membuka output stream.")
                            }
                        }
                    } else {
                        throw Exception("Gagal membuat entri file di MediaStore.")
                    }
                } else {
                    // Pre-Q external storage fallback
                    val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadDir.exists()) {
                        downloadDir.mkdirs()
                    }
                    val file = File(downloadDir, fileName)
                    DocxGenerator.generateDocx(rpp, file)
                    _exportStatus.value = "Berhasil disimpan ke Folder Downloads: ${file.absolutePath}"
                }
            } catch (e: Exception) {
                _exportStatus.value = "Gagal mengekspor file: ${e.localizedMessage}"
            }
        }
    }
}
