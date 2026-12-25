package com.example.data.gas

data class SheetColumnSpec(
    val col: String,
    val header: String,
    val type: String,
    val description: String,
)

data class DeploymentStep(
    val stepNumber: Int,
    val title: String,
    val detail: String,
)

object AppsScriptBlueprint {

    val schemaColumns: List<SheetColumnSpec> = listOf(
        SheetColumnSpec("A", "ID", "String", "ID unik baris (otomatis dibuat UUID)"),
        SheetColumnSpec("B", "NIM", "String", "Nomor Induk Mahasiswa"),
        SheetColumnSpec("C", "Nama", "String", "Nama lengkap mahasiswa"),
        SheetColumnSpec("D", "MataKuliah", "String", "Nama atau kode mata kuliah"),
        SheetColumnSpec("E", "Semester", "String", "Contoh: 2025/2026 Ganjil"),
        SheetColumnSpec("F", "Tugas", "Number", "Nilai tugas (0–100)"),
        SheetColumnSpec("G", "UTS", "Number", "Nilai Ujian Tengah Semester (0–100)"),
        SheetColumnSpec("H", "UAS", "Number", "Nilai Ujian Akhir Semester (0–100)"),
        SheetColumnSpec("I", "NilaiAkhir", "Number", "Otomatis: bobot Tugas/UTS/UAS"),
        SheetColumnSpec("J", "Grade", "String", "Otomatis: A (≥85), B (≥70), C (≥60), D (≥50), E"),
        SheetColumnSpec("K", "UpdatedAt", "ISO Date", "Waktu pembaruan terakhir"),
    )

    val deploymentSteps: List<DeploymentStep> = listOf(
        DeploymentStep(
            1,
            "Buat Google Spreadsheet Baru",
            "Buka sheets.google.com, buat spreadsheet baru misalnya \"Database Nilai Mahasiswa\".",
        ),
        DeploymentStep(
            2,
            "Buka Editor Google Apps Script",
            "Klik menu Ekstensi → Apps Script. Hapus isi fungsi default di file Code.gs.",
        ),
        DeploymentStep(
            3,
            "Tempel Kode Code.gs",
            "Salin seluruh kode di bawah ini lalu tempel ke Code.gs. Sheet \"Nilai\" dan baris header A–K akan dibuat otomatis saat pertama kali dipanggil. (Opsional: isi API_TOKEN untuk keamanan.)",
        ),
        DeploymentStep(
            4,
            "Deploy sebagai Web App",
            "Klik Terapkan (Deploy) → Deployment baru → pilih jenis \"Aplikasi web\". Atur \"Jalankan sebagai\" ke Saya, dan \"Yang memiliki akses\" ke Siapa saja (Anyone), lalu klik Terapkan dan beri izin.",
        ),
        DeploymentStep(
            5,
            "Hubungkan URL ke NilaiSheet",
            "Salin URL Web App yang berakhiran /exec, tempelkan pada kolom URL di atas, lalu tekan \"Simpan & Tes Koneksi\".",
        ),
    )

    val formulaNilaiAkhir: String = "=IF(AND(F2=\"\",G2=\"\",H2=\"\"),\"\",ROUND(F2*0.3+G2*0.3+H2*0.4,2))"
    val formulaGrade: String = "=IF(I2=\"\",\"\",IF(I2>=85,\"A\",IF(I2>=70,\"B\",IF(I2>=60,\"C\",IF(I2>=50,\"D\",\"E\")))))"

    val templateHeaderCsv: String = listOf(
        "ID,NIM,Nama,MataKuliah,Semester,Tugas,UTS,UAS,NilaiAkhir,Grade,UpdatedAt",
        "tpl-001,230101001,Nama Mahasiswa Contoh,Algoritma & Pemrograman,2025/2026 Ganjil,88,85,90,87.9,A,2025-10-01T08:00:00.000Z",
    ).joinToString("\n")

    val templateHeaderTsv: String = listOf(
        "ID\tNIM\tNama\tMataKuliah\tSemester\tTugas\tUTS\tUAS\tNilaiAkhir\tGrade\tUpdatedAt",
        "tpl-001\t230101001\tNama Mahasiswa Contoh\tAlgoritma & Pemrograman\t2025/2026 Ganjil\t88\t85\t90\t87.9\tA\t2025-10-01T08:00:00.000Z",
    ).joinToString("\n")

    val codeGsSource: String = """
/**
 * Backend API Google Apps Script untuk NilaiSheet
 * Sistem Manajemen Nilai Mahasiswa berbasis Google Sheets
 *
 * Cara membuat template otomatis:
 * 1. Tempel seluruh kode ini ke Code.gs lalu Simpan.
 * 2. Pilih fungsi "setupTemplate" di toolbar atas, lalu klik "Run".
 *    (Tab "Nilai" + format warna + validasi + tab "Dashboard" otomatis dibuat!)
 * 3. Deploy -> New deployment -> Web app (Execute as: Me, Access: Anyone).
 */

const SHEET_NAME = 'Nilai';
const DASHBOARD_NAME = 'Dashboard';
const API_TOKEN = ''; // Opsional: isi token rahasia jika ingin autentikasi

const HEADERS = [
  'ID', 'NIM', 'Nama', 'MataKuliah', 'Semester',
  'Tugas', 'UTS', 'UAS', 'NilaiAkhir', 'Grade', 'UpdatedAt'
];

/**
 * Jalankan SEKALI dari editor Apps Script untuk membuat template lengkap:
 * - Tab "Nilai" dengan header hijau emerald, freeze row 1, filter, validasi 0-100,
 *   conditional formatting Grade A–E, dan lebar kolom otomatis.
 * - Tab "Dashboard" berisi ringkasan KPI & distribusi Grade otomatis.
 */
function setupTemplate() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = getOrCreateSheet();

  // Atur lebar kolom agar rapi
  const widths = [120, 120, 210, 190, 145, 75, 75, 75, 95, 70, 165];
  widths.forEach(function(w, idx) { sheet.setColumnWidth(idx + 1, w); });

  // Format header
  const headerRange = sheet.getRange(1, 1, 1, HEADERS.length);
  headerRange
    .setFontWeight('bold')
    .setBackground('#0B6B53')
    .setFontColor('#FFFFFF')
    .setHorizontalAlignment('center')
    .setVerticalAlignment('middle');
  sheet.setRowHeight(1, 34);
  sheet.setFrozenRows(1);

  // Validasi nilai angka 0 - 100 pada kolom Tugas, UTS, UAS (F2:H500)
  const scoreRule = SpreadsheetApp.newDataValidation()
    .requireNumberBetween(0, 100)
    .setAllowInvalid(false)
    .setHelpText('Masukkan angka antara 0 hingga 100')
    .build();
  sheet.getRange('F2:H500').setDataValidation(scoreRule);

  // Conditional formatting warna Grade (kolom J)
  const gradeRange = sheet.getRange('J2:J500');
  const rules = [
    ['A', '#D8F3E9', '#0B6B53'],
    ['B', '#D8EDF5', '#1D6A8A'],
    ['C', '#FFF0D1', '#B87000'],
    ['D', '#FFE5D9', '#C2410C'],
    ['E', '#FDE2E2', '#B91C1C']
  ].map(function(cfg) {
    return SpreadsheetApp.newConditionalFormatRule()
      .whenTextEqualTo(cfg[0])
      .setBackground(cfg[1])
      .setFontColor(cfg[2])
      .setBold(true)
      .setRanges([gradeRange])
      .build();
  });
  sheet.setConditionalFormatRules(rules);

  // Format angka kolom Nilai
  sheet.getRange('F2:I500').setNumberFormat('0.0');
  sheet.getRange('J2:J500').setHorizontalAlignment('center');

  // Filter otomatis
  if (!sheet.getFilter()) {
    sheet.getRange(1, 1, 1, HEADERS.length).createFilter();
  }

  // Buat tab Dashboard ringkasan otomatis
  let dash = ss.getSheetByName(DASHBOARD_NAME);
  if (!dash) {
    dash = ss.insertSheet(DASHBOARD_NAME);
  }
  dash.clear();
  dash.setColumnWidth(1, 220);
  dash.setColumnWidth(2, 130);
  dash.setColumnWidth(3, 130);

  dash.getRange('A1:C1').merge()
    .setValue('DASHBOARD NILAI MAHASISWA')
    .setBackground('#0B6B53').setFontColor('#FFFFFF')
    .setFontWeight('bold').setFontSize(14)
    .setHorizontalAlignment('center').setVerticalAlignment('middle');
  dash.setRowHeight(1, 40);

  dash.getRange('A3:B7').setValues([
    ['Total Data Mahasiswa', '=COUNTA(Nilai!B2:B500)'],
    ['Rata-rata Nilai Akhir', '=IFERROR(AVERAGE(Nilai!I2:I500),0)'],
    ['Tingkat Kelulusan (>=60)', '=IFERROR(COUNTIF(Nilai!I2:I500,">=60")/COUNTA(Nilai!I2:I500),0)'],
    ['Nilai Tertinggi', '=IFERROR(MAX(Nilai!I2:I500),0)'],
    ['Nilai Terendah', '=IFERROR(MIN(Nilai!I2:I500),0)']
  ]);
  dash.getRange('A3:A7').setFontWeight('bold').setBackground('#EAF0ED');
  dash.getRange('B4').setNumberFormat('0.00');
  dash.getRange('B5').setNumberFormat('0.0%');
  dash.getRange('B6:B7').setNumberFormat('0.0');

  dash.getRange('A9:C9').setValues([['Distribusi Grade', 'Jumlah', 'Persentase']])
    .setFontWeight('bold').setBackground('#2F5D62').setFontColor('#FFFFFF');
  dash.getRange('A10:C14').setValues([
    ['A', '=COUNTIF(Nilai!J2:J500,"A")', '=IFERROR(B10/COUNTA(Nilai!B2:B500),0)'],
    ['B', '=COUNTIF(Nilai!J2:J500,"B")', '=IFERROR(B11/COUNTA(Nilai!B2:B500),0)'],
    ['C', '=COUNTIF(Nilai!J2:J500,"C")', '=IFERROR(B12/COUNTA(Nilai!B2:B500),0)'],
    ['D', '=COUNTIF(Nilai!J2:J500,"D")', '=IFERROR(B13/COUNTA(Nilai!B2:B500),0)'],
    ['E', '=COUNTIF(Nilai!J2:J500,"E")', '=IFERROR(B14/COUNTA(Nilai!B2:B500),0)']
  ]);
  dash.getRange('C10:C14').setNumberFormat('0.0%');
  dash.getRange('A10:A14').setHorizontalAlignment('center').setFontWeight('bold');
}

function getOrCreateSheet() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  let sheet = ss.getSheetByName(SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(SHEET_NAME);
    sheet.appendRow(HEADERS);
    sheet.getRange(1, 1, 1, HEADERS.length)
      .setFontWeight('bold')
      .setBackground('#0B6B53')
      .setFontColor('#FFFFFF');
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function jsonResponse(payload) {
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}

function isAuthorized(token) {
  if (!API_TOKEN) return true;
  return String(token || '') === API_TOKEN;
}

function computeFinal(tugas, uts, uas, wTugas, wUts, wUas) {
  const wt = (wTugas !== undefined) ? Number(wTugas) : 30;
  const wu = (wUts !== undefined) ? Number(wUts) : 30;
  const wa = (wUas !== undefined) ? Number(wUas) : 40;
  const raw = (Number(tugas) * wt + Number(uts) * wu + Number(uas) * wa) / 100;
  return Math.round(Math.max(0, Math.min(100, raw)) * 100) / 100;
}

function computeGrade(score) {
  if (score >= 85) return 'A';
  if (score >= 70) return 'B';
  if (score >= 60) return 'C';
  if (score >= 50) return 'D';
  return 'E';
}

function rowToObject(row, rowIndex) {
  return {
    id: String(row[0] || ''),
    rowIndex: rowIndex,
    nim: String(row[1] || ''),
    nama: String(row[2] || ''),
    mataKuliah: String(row[3] || ''),
    semester: String(row[4] || ''),
    tugas: Number(row[5] || 0),
    uts: Number(row[6] || 0),
    uas: Number(row[7] || 0),
    nilaiAkhir: Number(row[8] || 0),
    grade: String(row[9] || computeGrade(Number(row[8] || 0))),
    updatedAt: String(row[10] || '')
  };
}

function doGet(e) {
  try {
    const params = (e && e.parameter) ? e.parameter : {};
    if (!isAuthorized(params.token)) {
      return jsonResponse({ status: 'error', message: 'Token API tidak valid.' });
    }

    const sheet = getOrCreateSheet();
    const values = sheet.getDataRange().getValues();
    const records = [];

    for (let i = 1; i < values.length; i++) {
      const r = values[i];
      if (!r[1] && !r[2]) continue; // Lewati baris kosong
      records.push(rowToObject(r, i + 1));
    }

    return jsonResponse({
      status: 'ok',
      message: 'Berhasil mengambil data nilai.',
      data: records,
      updatedAt: new Date().toISOString()
    });
  } catch (err) {
    return jsonResponse({ status: 'error', message: String(err) });
  }
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(10000);
    const body = JSON.parse((e.postData && e.postData.contents) ? e.postData.contents : '{}');

    if (!isAuthorized(body.token)) {
      return jsonResponse({ status: 'error', message: 'Token API tidak valid.' });
    }

    const sheet = getOrCreateSheet();
    const action = String(body.action || '').toLowerCase();
    const now = new Date().toISOString();

    if (action === 'create') {
      const id = body.id || Utilities.getUuid();
      const tugas = Number(body.tugas || 0);
      const uts = Number(body.uts || 0);
      const uas = Number(body.uas || 0);
      const nilaiAkhir = computeFinal(tugas, uts, uas, body.wTugas, body.wUts, body.wUas);
      const grade = computeGrade(nilaiAkhir);
      const row = [
        id, String(body.nim || '').trim(), String(body.nama || '').trim(),
        String(body.mataKuliah || '').trim(), String(body.semester || '').trim(),
        tugas, uts, uas, nilaiAkhir, grade, now
      ];
      sheet.appendRow(row);
      const rowIndex = sheet.getLastRow();
      return jsonResponse({
        status: 'ok',
        message: 'Data nilai berhasil ditambahkan.',
        record: rowToObject(row, rowIndex)
      });
    }

    if (action === 'update') {
      const values = sheet.getDataRange().getValues();
      let targetRow = -1;
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][0]) === String(body.id)) {
          targetRow = i + 1;
          break;
        }
      }
      if (targetRow === -1) {
        return jsonResponse({ status: 'error', message: 'Data dengan ID tersebut tidak ditemukan.' });
      }
      const tugas = Number(body.tugas || 0);
      const uts = Number(body.uts || 0);
      const uas = Number(body.uas || 0);
      const nilaiAkhir = computeFinal(tugas, uts, uas, body.wTugas, body.wUts, body.wUas);
      const grade = computeGrade(nilaiAkhir);
      const row = [
        String(body.id), String(body.nim || '').trim(), String(body.nama || '').trim(),
        String(body.mataKuliah || '').trim(), String(body.semester || '').trim(),
        tugas, uts, uas, nilaiAkhir, grade, now
      ];
      sheet.getRange(targetRow, 1, 1, HEADERS.length).setValues([row]);
      return jsonResponse({
        status: 'ok',
        message: 'Data nilai berhasil diperbarui.',
        record: rowToObject(row, targetRow)
      });
    }

    if (action === 'delete') {
      const values = sheet.getDataRange().getValues();
      let targetRow = -1;
      for (let i = 1; i < values.length; i++) {
        if (String(values[i][0]) === String(body.id)) {
          targetRow = i + 1;
          break;
        }
      }
      if (targetRow === -1) {
        return jsonResponse({ status: 'error', message: 'Data dengan ID tersebut tidak ditemukan.' });
      }
      sheet.deleteRow(targetRow);
      return jsonResponse({ status: 'ok', message: 'Data nilai berhasil dihapus.' });
    }

    return jsonResponse({ status: 'error', message: 'Aksi tidak dikenal: ' + action });
  } catch (err) {
    return jsonResponse({ status: 'error', message: String(err) });
  } finally {
    lock.releaseLock();
  }
}
    """.trimIndent()
}
