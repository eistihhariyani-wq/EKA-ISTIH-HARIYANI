package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.RppEntity
import com.example.data.model.RppData
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RppScreen(
    viewModel: RppViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentRpp by viewModel.currentRpp.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatus.collectAsStateWithLifecycle()
    val savedRpps by viewModel.savedRpps.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0: Form, 1: History
    val moshi = remember { Moshi.Builder().add(KotlinJsonAdapterFactory()).build() }

    // Handle alerts for export completion
    LaunchedEffect(exportStatus) {
        exportStatus?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.resetExportStatus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "RPP Generator KBC",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Error Message Banner
            AnimatedVisibility(
                visible = errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                errorMessage?.let { msg ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        onClick = { viewModel.resetError() }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Error",
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Error Pengolahan RPP",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = msg,
                                    fontSize = 13.sp
                                )
                            }
                            IconButton(onClick = { viewModel.resetError() }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Tutup"
                                )
                            }
                        }
                    }
                }
            }

            if (currentRpp != null) {
                // We have a generated RPP ready for viewing
                RppPreviewLayout(
                    rpp = currentRpp!!,
                    onBack = { viewModel.selectRpp(currentRpp!!) },
                    onDownload = { viewModel.exportToWord(context, currentRpp!!) },
                    onEditBack = {
                        viewModel.selectRpp(currentRpp!!)
                        activeTab = 0
                    },
                    onClearPreview = {
                        // handled locally by backing out
                    }
                )
            } else {
                // Tab Selection
                TabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buat RPP Baru")
                            }
                        },
                        modifier = Modifier.testTag("tab_form")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Riwayat RPP")
                            }
                        },
                        modifier = Modifier.testTag("tab_history")
                    )
                }

                if (activeTab == 0) {
                    RppFormLayout(
                        viewModel = viewModel,
                        isGenerating = isGenerating,
                        onGenerate = { viewModel.generateRppWithAi() }
                    )
                } else {
                    RppHistoryLayout(
                        savedRpps = savedRpps,
                        moshi = moshi,
                        onSelect = { entity ->
                            try {
                                val rpp = moshi.adapter(RppData::class.java).fromJson(entity.rppJson)
                                if (rpp != null) {
                                    viewModel.selectRpp(rpp)
                                } else {
                                    throw Exception("Format data tidak valid.")
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Gagal memuat RPP: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDelete = { id -> viewModel.deleteRpp(id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RppFormLayout(
    viewModel: RppViewModel,
    isGenerating: Boolean,
    onGenerate: () -> Unit
) {
    val namaMadrasah by viewModel.namaMadrasah.collectAsStateWithLifecycle()
    val namaGuru by viewModel.namaGuru.collectAsStateWithLifecycle()
    val mataPelajaran by viewModel.mataPelajaran.collectAsStateWithLifecycle()
    val faseKelasSemester by viewModel.faseKelasSemester.collectAsStateWithLifecycle()
    val alokasiWaktu by viewModel.alokasiWaktu.collectAsStateWithLifecycle()
    val temaUtama by viewModel.temaUtama.collectAsStateWithLifecycle()
    val materiTambahan by viewModel.materiTambahan.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero / Header Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Asisten RPP & Modul Ajar KBC",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gunakan kekuatan AI untuk menyusun Rencana Pelaksanaan Pembelajaran (RPP) Pembelajaran Mendalam dengan Insersi Kurikulum Cinta (KBC) secara otomatis, sesuai standardisasi Madrasah.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Text(
            text = "Informasi Dasar RPP",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.Start)
                .padding(bottom = 12.dp)
        )

        OutlinedTextField(
            value = namaMadrasah,
            onValueChange = { viewModel.namaMadrasah.value = it },
            label = { Text("Nama Madrasah / Sekolah") },
            leadingIcon = { Icon(Icons.Default.School, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("input_nama_madrasah"),
            singleLine = true
        )

        OutlinedTextField(
            value = namaGuru,
            onValueChange = { viewModel.namaGuru.value = it },
            label = { Text("Nama Guru") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("input_nama_guru"),
            singleLine = true
        )

        OutlinedTextField(
            value = mataPelajaran,
            onValueChange = { viewModel.mataPelajaran.value = it },
            label = { Text("Mata Pelajaran") },
            leadingIcon = { Icon(Icons.Default.Book, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("input_mata_pelajaran"),
            singleLine = true
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            OutlinedTextField(
                value = faseKelasSemester,
                onValueChange = { viewModel.faseKelasSemester.value = it },
                label = { Text("Fase/Kelas/Semester") },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
                    .testTag("input_fase_kelas"),
                singleLine = true
            )
            OutlinedTextField(
                value = alokasiWaktu,
                onValueChange = { viewModel.alokasiWaktu.value = it },
                label = { Text("Alokasi Waktu") },
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp)
                    .testTag("input_alokasi_waktu"),
                singleLine = true
            )
        }

        OutlinedTextField(
            value = temaUtama,
            onValueChange = { viewModel.temaUtama.value = it },
            label = { Text("Tema Utama / Topik Pembelajaran") },
            leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("input_tema_utama"),
            singleLine = true
        )

        OutlinedTextField(
            value = materiTambahan,
            onValueChange = { viewModel.materiTambahan.value = it },
            label = { Text("Catatan / Materi Tambahan (Opsional)") },
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .padding(bottom = 20.dp)
                .testTag("input_materi_tambahan"),
            maxLines = 4
        )

        if (isGenerating) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "AI sedang menyusun RPP Lengkap...",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Menganalisis Kesiapan, Desain, Pengalaman Belajar (Memaham, Mengaplikasi, Mengevaluasi) dan Asesmen...",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        } else {
            Button(
                onClick = onGenerate,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "Proses RPP dengan AI",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
fun RppHistoryLayout(
    savedRpps: List<RppEntity>,
    moshi: Moshi,
    onSelect: (RppEntity) -> Unit,
    onDelete: (Int) -> Unit
) {
    if (savedRpps.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Belum Ada Riwayat RPP",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "RPP yang Anda hasilkan menggunakan AI akan otomatis tersimpan di sini agar mudah dibaca kembali.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(savedRpps) { entity ->
                val dateStr = try {
                    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                    sdf.format(Date(entity.dateCreated))
                } catch (e: Exception) {
                    ""
                }

                Card(
                    onClick = { onSelect(entity) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_item_${entity.id}"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .size(36.dp)
                                .padding(end = 12.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entity.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Dibuat pada: $dateStr",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDelete(entity.id) },
                            modifier = Modifier.testTag("delete_button_${entity.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Hapus Riwayat",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RppPreviewLayout(
    rpp: RppData,
    onBack: () -> Unit,
    onDownload: () -> Unit,
    onEditBack: () -> Unit,
    onClearPreview: () -> Unit
) {
    var previewMode by remember { mutableStateOf(0) } // 0: Beautiful Styled Cards, 1: Simulated PDF Table Sheet

    Column(modifier = Modifier.fillMaxSize()) {
        // Preview Header Action Bar
        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                        Text(
                            text = "Draft RPP AI Selesai",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    Row {
                        IconButton(
                            onClick = { previewMode = if (previewMode == 0) 1 else 0 }
                        ) {
                            Icon(
                                imageVector = if (previewMode == 0) Icons.Default.GridView else Icons.Default.FormatAlignLeft,
                                contentDescription = "Ubah Tampilan"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onDownload,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("download_word_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unduh Word (.docx)", fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = onEditBack,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit Form", fontSize = 13.sp)
                    }
                }
            }
        }

        // Preview Content
        if (previewMode == 0) {
            // Option 0: Accordion / Rich Cards View
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Details Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "INFORMASI RENCANA PEMBELAJARAN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Divider(modifier = Modifier.padding(vertical = 8.dp))
                            MetadataRow("Nama Madrasah", rpp.namaMadrasah)
                            MetadataRow("Mata Pelajaran", rpp.mataPelajaran)
                            MetadataRow("Kelas / Semester", rpp.faseKelasSemester)
                            MetadataRow("Alokasi Waktu", rpp.alokasiWaktu)
                            MetadataRow("Tema Utama", rpp.temaUtama)
                            MetadataRow("Nama Guru", rpp.namaGuru)
                        }
                    }
                }

                // Section A
                item {
                    SectionCard(
                        title = "A. IDENTIFIKASI",
                        colorAccent = Color(0xFF1B5E20),
                        items = listOf(
                            "1. Mengidentifikasi Kesiapan Peserta Didik" to rpp.kesiapanPesertaDidik,
                            "2. Materi Pelajaran" to rpp.materiPelajaran,
                            "3. Menentukan Dimensi Profil Lulusan" to rpp.dimensiProfilLulusan,
                            "4. Tema Kurikulum Cinta" to rpp.temaKurikulumCinta,
                            "5. Materi Insersi Kurikulum Cinta" to rpp.materiInsersiKurikulumCinta
                        )
                    )
                }

                // Section B
                item {
                    SectionCard(
                        title = "B. DESAIN PEMBELAJARAN",
                        colorAccent = Color(0xFF0D47A1),
                        items = listOf(
                            "1. Menentukan capaian pembelajaran" to rpp.capaianPembelajaran,
                            "2. Menentukan topik pembelajaran yang kontekstual dan relevan" to rpp.topikKontekstual,
                            "3. Lintas Disiplin Ilmu Yang Relevan Dengan Materi Pelajaran" to rpp.lintasDisiplin,
                            "4. Menentukan Tujuan Pembelajaran" to rpp.tujuanPembelajaran,
                            "5a. Model Pembelajaran" to rpp.modelPembelajaran,
                            "5b. Strategi Pembelajaran" to rpp.strategiPembelajaran,
                            "5c. Metode Pembelajaran" to rpp.metodePembelajaran,
                            "5d. Kemitraan Pembelajaran" to rpp.kemitraanPembelajaran,
                            "5e. Lingkungan Pembelajaran" to rpp.lingkunganPembelajaran,
                            "5f. Pemanfaatan Digital" to rpp.pemanfaatanDigital
                        )
                    )
                }

                // Section C
                item {
                    SectionCard(
                        title = "C. PENGALAMAN BELAJAR",
                        colorAccent = Color(0xFFE65100),
                        items = listOf(
                            "1. Merancang pembelajaran berkesadaran, bermakna, menggembirakan" to rpp.prinsipPembelajaran,
                            "2a. Langkah Kegiatan Awal" to rpp.kegiatanAwal,
                            "2b. Kegiatan Inti: Memaham" to rpp.kegiatanIntiMemaham,
                            "2c. Kegiatan Inti: Mengaplikasi" to rpp.kegiatanIntiMengaplikasi,
                            "2d. Kegiatan Inti: Mengevaluasi" to rpp.kegiatanIntiMengevaluasi,
                            "2e. Langkah Kegiatan Penutup" to rpp.kegiatanPenutup,
                            "4. Karakter Dimensi Profil Lulusan & Insersi Kurikulum Cinta" to rpp.pencapaianKarakter
                        )
                    )
                }

                // Section D
                item {
                    SectionCard(
                        title = "D. ASESMEN",
                        colorAccent = Color(0xFFB71C1C),
                        items = listOf(
                            "A. Asesmen pada awal pembelajaran" to rpp.asesmenAwal,
                            "B. Asesmen pada proses pembelajaran" to rpp.asesmenProses,
                            "C. Asesmen pada akhir pembelajaran" to rpp.asesmenAkhir
                        )
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        } else {
            // Option 1: Simulated PDF Table Sheet View (Horizontal and Vertical scrollable for authenticity)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE0E0E0))
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Header text
                    Text(
                        text = "RPP/MODUL AJAR",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "PEMBELAJARAN MENDALAM INSERSI KBC",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Simulated key-values
                    PdfKeyValueLine("Nama Madrasah", rpp.namaMadrasah)
                    PdfKeyValueLine("Nama Guru", rpp.namaGuru)
                    PdfKeyValueLine("Mata Pelajaran", rpp.mataPelajaran)
                    PdfKeyValueLine("Fase/Kelas/Semester", rpp.faseKelasSemester)
                    PdfKeyValueLine("Alokasi Waktu", rpp.alokasiWaktu)
                    PdfKeyValueLine("Tema Utama/Topik", rpp.temaUtama)

                    Spacer(modifier = Modifier.height(16.dp))

                    // THE PDF TABLE WITH EXACT GRID LINES
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.Black)
                    ) {
                        // Section A Header Row
                        PdfHeaderRow("A", "IDENTIFIKASI:")
                        PdfItemRow(" ", "1", "Mengidentifikasi Kesiapan Peserta Didik", rpp.kesiapanPesertaDidik)
                        PdfItemRow(" ", "2", "Materi Pelajaran", rpp.materiPelajaran)
                        PdfItemRow(" ", "3", "Menentukan Dimensi Profil Lulusan", rpp.dimensiProfilLulusan)
                        PdfItemRow(" ", "4", "Tema Kurikulum Cinta", rpp.temaKurikulumCinta)
                        PdfItemRow(" ", "5", "Materi Insersi Kurikulum Cinta", rpp.materiInsersiKurikulumCinta)

                        // Section B Header Row
                        PdfHeaderRow("B", "DESAIN PEMBELAJARAN:")
                        PdfItemRow(" ", "1", "Menentukan capaian pembelajaran", rpp.capaianPembelajaran)
                        PdfItemRow(" ", "2", "Menentukan topik pembelajaran yang kontekstual dan relevan", rpp.topikKontekstual)
                        PdfItemRow(" ", "3", "Lintas Disiplin Ilmu Yang Relevan Dengan Materi Pelajaran", rpp.lintasDisiplin)
                        PdfItemRow(" ", "4", "Menentukan Tujuan Pembelajaran", rpp.tujuanPembelajaran)
                        PdfItemRow(" ", "5", "Menentukan kerangka pembelajaran", "")
                        PdfItemRow(" ", " ", "a. Menentukan Model Pembelajaran", rpp.modelPembelajaran)
                        PdfItemRow(" ", " ", "b. Menentukan Strategi Pembelajaran", rpp.strategiPembelajaran)
                        PdfItemRow(" ", " ", "c. Menentukan Metode Pembelajaran", rpp.metodePembelajaran)
                        PdfItemRow(" ", " ", "d. Menentukan Kemitraan Pembelajaran", rpp.kemitraanPembelajaran)
                        PdfItemRow(" ", " ", "e. Menentukan Lingkungan Pembelajaran", rpp.lingkunganPembelajaran)
                        PdfItemRow(" ", " ", "f. Menentukan Pemanfaatan Digital", rpp.pemanfaatanDigital)

                        // Section C Header Row
                        PdfHeaderRow("C", "PENGALAMAN BELAJAR:")
                        PdfItemRow(" ", "1", "Merancang pembelajaran dengan prinsip berkesadaran, bermakna, dan menggembirakan", rpp.prinsipPembelajaran)
                        PdfItemRow(" ", "2", "Merancang tahapan pembelajaran dengan langkah-langkah sebagai berikut:", "")
                        PdfItemRow(" ", " ", "Kegiatan awal", rpp.kegiatanAwal)
                        PdfItemRow(" ", " ", "Kegiatan inti: Memaham", rpp.kegiatanIntiMemaham)
                        PdfItemRow(" ", " ", "Kegiatan inti: Mengaplikasi", rpp.kegiatanIntiMengaplikasi)
                        PdfItemRow(" ", " ", "Kegiatan inti: mengevaluasi", rpp.kegiatanIntiMengevaluasi)
                        PdfItemRow(" ", " ", "Penutup: mendeskripsikan pengalaman belajar memahami, mengaplikasi, dan merefleksi", rpp.kegiatanPenutup)
                        PdfItemRow(" ", "4", "Mencerminkan Pencapaian Karakter Dimensi Profil Lulusan dan Tema - Insersi Materi Kurikulum Cinta", rpp.pencapaianKarakter)

                        // Section D Header Row
                        PdfHeaderRow("D", "ASESMEN:")
                        PdfItemRow(" ", "A", "Asesmen pada awal pembelajaran", rpp.asesmenAwal)
                        PdfItemRow(" ", "B", "Asesmen pada proses pembelajaran", rpp.asesmenProses)
                        PdfItemRow(" ", "C", "Asesmen pada akhir pembelajaran", rpp.asesmenAkhir)
                    }
                }
            }
        }
    }
}

@Composable
fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = Modifier.width(130.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = ":  $value",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun SectionCard(
    title: String,
    colorAccent: Color,
    items: List<Pair<String, String>>
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, colorAccent.copy(alpha = 0.3f))
    ) {
        Column {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorAccent)
                    .padding(vertical = 8.dp, horizontal = 16.dp)
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp
                )
            }

            // Items List
            Column(modifier = Modifier.padding(12.dp)) {
                items.forEachIndexed { index, pair ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(
                            text = pair.first,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colorAccent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = pair.second.ifEmpty { "Data belum diisi..." },
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (index < items.size - 1) {
                        Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
fun PdfKeyValueLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            modifier = Modifier.width(150.dp),
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = ": $value",
            fontSize = 12.sp
        )
    }
}

@Composable
fun PdfHeaderRow(letter: String, title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, Color.Black)
            .background(Color(0xFFF5F5F5))
            .padding(vertical = 4.dp)
    ) {
        // Col 1
        Text(
            text = letter,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .width(28.dp)
                .padding(start = 4.dp),
            textAlign = TextAlign.Center
        )
        Divider(
            color = Color.Black,
            modifier = Modifier
                .fillMaxHeight()
                .width(0.5.dp)
        )
        // Col 2 & 3 merged
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        )
    }
}

@Composable
fun PdfItemRow(col1: String, col2: String, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, Color.Black)
            .height(IntrinsicSize.Min)
    ) {
        // Col 1
        Text(
            text = col1,
            fontSize = 11.sp,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(Color.Black)
        )
        // Col 2
        Text(
            text = col2,
            fontSize = 11.sp,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(Color.Black)
        )
        // Col 3
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(Color.Black)
        )
        // Col 4 (AI Output)
        Text(
            text = value.ifEmpty { "-" },
            fontSize = 10.sp,
            modifier = Modifier
                .weight(1.2f)
                .padding(6.dp)
        )
    }
}
