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

    val accountSchemaColumns: List<SheetColumnSpec> = listOf(
        SheetColumnSpec("A", "UsernameOrNIM", "String", "Username Admin atau NIM Mahasiswa"),
        SheetColumnSpec("B", "Nama", "String", "Nama tampilan pengguna"),
        SheetColumnSpec("C", "Role", "String", "ADMIN atau STUDENT"),
        SheetColumnSpec("D", "PasswordHash", "Hash", "SHA-256 + salt (tidak menyimpan password asli)"),
        SheetColumnSpec("E", "Salt", "String", "Salt acak unik per akun"),
        SheetColumnSpec("F", "UpdatedAt", "ISO Date", "Waktu pembaruan akun"),
    )

    val deploymentSteps: List<DeploymentStep> = listOf(
        DeploymentStep(
            1,
            "Buat Google Spreadsheet Baru",
            "Buka sheets.google.com, buat spreadsheet baru misalnya \"Database Nilai Mahasiswa\".",
        ),
        DeploymentStep(
            2,
            "Tempel Kode Code.gs",
            "Klik Ekstensi → Apps Script, hapus isi default, lalu tempel seluruh kode di bawah ini dan simpan.",
        ),
        DeploymentStep(
            3,
            "Jalankan setupTemplate()",
            "Pilih fungsi setupTemplate di toolbar Apps Script lalu klik Run. Tab \"Nilai\", \"Akun\", dan \"Dashboard\" akan dibuat otomatis.",
        ),
        DeploymentStep(
            4,
            "Deploy sebagai Web App",
            "Klik Terapkan (Deploy) → Deployment baru → jenis \"Aplikasi web\". Atur \"Jalankan sebagai\" ke Saya dan \"Yang memiliki akses\" ke Siapa saja (Anyone).",
        ),
        DeploymentStep(
            5,
            "Hubungkan URL & Aktivasi Admin",
            "Tempel URL Web App (/exec) di kolom koneksi, lalu buat akun Admin pertama Anda langsung dari tab Login Admin.",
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
 * Mendukung Login Role ADMIN & STUDENT (Password ter-hash SHA-256 + salt)
 * serta database Nilai di Google Sheets.
 *
 * Langkah singkat:
 * 1. Tempel kode ini ke Code.gs lalu Simpan.
 * 2. Pilih fungsi "setupTemplate" di toolbar atas lalu klik "Run" (sekali saja).
 * 3. Deploy -> New deployment -> Web app (Execute as: Me, Access: Anyone).
 */

const SHEET_NAME = 'Nilai';
const ACCOUNTS_SHEET_NAME = 'Akun';
const DASHBOARD_NAME = 'Dashboard';
const API_TOKEN = ''; // Opsional: token ekstra di level aplikasi
const SESSION_TTL_SECONDS = 60 * 60 * 6; // 6 jam

const HEADERS = [
  'ID', 'NIM', 'Nama', 'MataKuliah', 'Semester',
  'Tugas', 'UTS', 'UAS', 'NilaiAkhir', 'Grade', 'UpdatedAt'
];

const ACCOUNT_HEADERS = [
  'UsernameOrNIM', 'Nama', 'Role', 'PasswordHash', 'Salt', 'UpdatedAt'
];

function setupTemplate() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const sheet = getOrCreateSheet();
  getOrCreateAccountsSheet();

  const widths = [120, 120, 210, 190, 145, 75, 75, 75, 95, 70, 165];
  widths.forEach(function(w, idx) { sheet.setColumnWidth(idx + 1, w); });

  sheet.getRange(1, 1, 1, HEADERS.length)
    .setFontWeight('bold')
    .setBackground('#0B6B53')
    .setFontColor('#FFFFFF')
    .setHorizontalAlignment('center')
    .setVerticalAlignment('middle');
  sheet.setRowHeight(1, 34);
  sheet.setFrozenRows(1);

  const scoreRule = SpreadsheetApp.newDataValidation()
    .requireNumberBetween(0, 100)
    .setAllowInvalid(false)
    .setHelpText('Masukkan angka antara 0 hingga 100')
    .build();
  sheet.getRange('F2:H500').setDataValidation(scoreRule);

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

  sheet.getRange('F2:I500').setNumberFormat('0.0');
  sheet.getRange('J2:J500').setHorizontalAlignment('center');

  if (!sheet.getFilter()) {
    sheet.getRange(1, 1, 1, HEADERS.length).createFilter();
  }

  let dash = ss.getSheetByName(DASHBOARD_NAME);
  if (!dash) dash = ss.insertSheet(DASHBOARD_NAME);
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
    ['Tingkat Kelulusan (>=60)', '=IFERROR(COUNTIF(Nilai!I2:I500,">=60")/COUNTA(Nilai!B2:B500),0)'],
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
      .setFontWeight('bold').setBackground('#0B6B53').setFontColor('#FFFFFF');
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function getOrCreateAccountsSheet() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  let sheet = ss.getSheetByName(ACCOUNTS_SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(ACCOUNTS_SHEET_NAME);
    sheet.appendRow(ACCOUNT_HEADERS);
    sheet.getRange(1, 1, 1, ACCOUNT_HEADERS.length)
      .setFontWeight('bold').setBackground('#2F5D62').setFontColor('#FFFFFF');
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function jsonResponse(payload) {
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}

function isApiTokenValid(token) {
  if (!API_TOKEN) return true;
  return String(token || '') === API_TOKEN;
}

function hashPassword(password, salt) {
  const digest = Utilities.computeDigest(
    Utilities.DigestAlgorithm.SHA_256,
    String(salt) + ':' + String(password),
    Utilities.Charset.UTF_8
  );
  return digest.map(function(b) {
    const hex = (b < 0 ? b + 256 : b).toString(16);
    return hex.length === 1 ? '0' + hex : hex;
  }).join('');
}

function constantTimeEquals(a, b) {
  const sa = String(a || '');
  const sb = String(b || '');
  if (sa.length !== sb.length) return false;
  let diff = 0;
  for (let i = 0; i < sa.length; i++) {
    diff |= sa.charCodeAt(i) ^ sb.charCodeAt(i);
  }
  return diff === 0;
}

function createSession(username, nama, role) {
  const token = Utilities.getUuid().replace(/-/g, '') + Utilities.getUuid().replace(/-/g, '');
  const session = { username: username, nama: nama, role: role };
  CacheService.getScriptCache().put('sess_' + token, JSON.stringify(session), SESSION_TTL_SECONDS);
  return { sessionToken: token, username: username, nama: nama, role: role };
}

function getSession(token) {
  if (!token) return null;
  const raw = CacheService.getScriptCache().get('sess_' + String(token));
  if (!raw) return null;
  try { return JSON.parse(raw); } catch (e) { return null; }
}

function hasAdminAccount() {
  const sheet = getOrCreateAccountsSheet();
  const values = sheet.getDataRange().getValues();
  for (let i = 1; i < values.length; i++) {
    if (String(values[i][2] || '').toUpperCase() === 'ADMIN') return true;
  }
  return false;
}

function computeFinal(tugas, kuis, uts, uas, wTugas, wKuis, wUts, wUas) {
  const wt = (wTugas !== undefined) ? Number(wTugas) : 30;
  const wk = (wKuis !== undefined) ? Number(wKuis) : 0;
  const wu = (wUts !== undefined) ? Number(wUts) : 30;
  const wa = (wUas !== undefined) ? Number(wUas) : 40;
  const raw = (Number(tugas) * wt + Number(kuis || 0) * wk + Number(uts) * wu + Number(uas) * wa) / 100;
  return Math.round(Math.max(0, Math.min(100, raw)) * 100) / 100;
}

function computeGrade(score, minA, minB, minC, minD) {
  const a = (minA !== undefined) ? Number(minA) : 85;
  const b = (minB !== undefined) ? Number(minB) : 70;
  const c = (minC !== undefined) ? Number(minC) : 60;
  const d = (minD !== undefined) ? Number(minD) : 50;
  if (score >= a) return 'A';
  if (score >= b) return 'B';
  if (score >= c) return 'C';
  if (score >= d) return 'D';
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
    if (!isApiTokenValid(params.token)) {
      return jsonResponse({ status: 'error', message: 'Token API tidak valid.' });
    }

    const action = String(params.action || 'list').toLowerCase();

    if (action === 'auth_status') {
      return jsonResponse({
        status: 'ok',
        adminConfigured: hasAdminAccount(),
        message: 'Status autentikasi siap.'
      });
    }

    const session = getSession(params.sessionToken);
    if (!session) {
      return jsonResponse({ status: 'error', message: 'Sesi tidak valid atau sudah berakhir. Silakan login kembali.' });
    }

    const sheet = getOrCreateSheet();
    const values = sheet.getDataRange().getValues();
    const records = [];

    if (action === 'list') {
      if (session.role !== 'ADMIN') {
        return jsonResponse({ status: 'error', message: 'Akses ditolak. Hanya Admin yang dapat melihat seluruh data.' });
      }
      for (let i = 1; i < values.length; i++) {
        const r = values[i];
        if (!r[1] && !r[2]) continue;
        records.push(rowToObject(r, i + 1));
      }
      return jsonResponse({
        status: 'ok',
        message: 'Berhasil mengambil data nilai.',
        data: records,
        updatedAt: new Date().toISOString()
      });
    }

    if (action === 'my_grades') {
      const targetNim = String(session.username || '').trim().toLowerCase();
      for (let i = 1; i < values.length; i++) {
        const r = values[i];
        if (!r[1] && !r[2]) continue;
        if (String(r[1] || '').trim().toLowerCase() === targetNim) {
          records.push(rowToObject(r, i + 1));
        }
      }
      return jsonResponse({
        status: 'ok',
        message: 'Berhasil mengambil nilai mahasiswa.',
        data: records,
        updatedAt: new Date().toISOString()
      });
    }

    return jsonResponse({ status: 'error', message: 'Aksi GET tidak dikenal: ' + action });
  } catch (err) {
    return jsonResponse({ status: 'error', message: String(err) });
  }
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(10000);
    const body = JSON.parse((e.postData && e.postData.contents) ? e.postData.contents : '{}');

    if (!isApiTokenValid(body.token)) {
      return jsonResponse({ status: 'error', message: 'Token API tidak valid.' });
    }

    const action = String(body.action || '').toLowerCase();
    const now = new Date().toISOString();

    // 1. Setup Admin pertama kali (otomatis terkunci jika Admin sudah ada)
    if (action === 'setup_admin') {
      if (hasAdminAccount()) {
        return jsonResponse({ status: 'error', message: 'Akun Admin sudah aktif. Silakan langsung login.' });
      }
      const username = String(body.username || '').trim();
      const nama = String(body.nama || 'Administrator').trim();
      const password = String(body.password || '');
      if (username.length < 3) {
        return jsonResponse({ status: 'error', message: 'Username admin minimal 3 karakter.' });
      }
      if (password.length < 6) {
        return jsonResponse({ status: 'error', message: 'Password admin minimal 6 karakter.' });
      }
      const salt = Utilities.getUuid();
      const hash = hashPassword(password, salt);
      getOrCreateAccountsSheet().appendRow([username, nama, 'ADMIN', hash, salt, now]);
      const sess = createSession(username, nama, 'ADMIN');
      return jsonResponse({
        status: 'ok',
        message: 'Akun Admin berhasil dibuat.',
        session: sess
      });
    }

    // 2. Login (ADMIN atau STUDENT)
    if (action === 'login') {
      const role = String(body.role || '').toUpperCase();
      const username = String(body.username || '').trim();
      const password = String(body.password || '');
      if (!username || !password) {
        return jsonResponse({ status: 'error', message: 'Username/NIM dan password wajib diisi.' });
      }
      const accSheet = getOrCreateAccountsSheet();
      const accRows = accSheet.getDataRange().getValues();
      for (let i = 1; i < accRows.length; i++) {
        const rowUser = String(accRows[i][0] || '').trim();
        const rowNama = String(accRows[i][1] || '').trim();
        const rowRole = String(accRows[i][2] || '').toUpperCase();
        const rowHash = String(accRows[i][3] || '');
        const rowSalt = String(accRows[i][4] || '');
        if (rowUser.toLowerCase() === username.toLowerCase() && rowRole === role) {
          const checkHash = hashPassword(password, rowSalt);
          if (constantTimeEquals(checkHash, rowHash)) {
            const sess = createSession(rowUser, rowNama || rowUser, rowRole);
            return jsonResponse({
              status: 'ok',
              message: 'Login berhasil.',
              session: sess
            });
          }
          return jsonResponse({ status: 'error', message: 'Password salah.' });
        }
      }
      return jsonResponse({
        status: 'error',
        message: role === 'ADMIN' ? 'Username Admin tidak ditemukan.' : 'Akun NIM mahasiswa belum terdaftar. Hubungi Admin.'
      });
    }

    // 3. Logout
    if (action === 'logout') {
      if (body.sessionToken) {
        CacheService.getScriptCache().remove('sess_' + String(body.sessionToken));
      }
      return jsonResponse({ status: 'ok', message: 'Berhasil keluar.' });
    }

    // Semua aksi di bawah ini WAJIB sesi ADMIN
    const session = getSession(body.sessionToken);
    if (!session || session.role !== 'ADMIN') {
      return jsonResponse({ status: 'error', message: 'Akses ditolak. Sesi Admin tidak valid atau sudah berakhir.' });
    }

    // 4. Tambah / Reset Akun Mahasiswa (hanya ADMIN)
    if (action === 'upsert_student_account') {
      const nim = String(body.nim || '').trim();
      const nama = String(body.nama || '').trim();
      const password = String(body.password || '');
      if (!nim || !nama) {
        return jsonResponse({ status: 'error', message: 'NIM dan nama mahasiswa wajib diisi.' });
      }
      if (password.length < 6) {
        return jsonResponse({ status: 'error', message: 'Password mahasiswa minimal 6 karakter.' });
      }
      const salt = Utilities.getUuid();
      const hash = hashPassword(password, salt);
      const accSheet = getOrCreateAccountsSheet();
      const accRows = accSheet.getDataRange().getValues();
      for (let i = 1; i < accRows.length; i++) {
        if (String(accRows[i][0] || '').trim().toLowerCase() === nim.toLowerCase() &&
            String(accRows[i][2] || '').toUpperCase() === 'STUDENT') {
          accSheet.getRange(i + 1, 1, 1, ACCOUNT_HEADERS.length)
            .setValues([[nim, nama, 'STUDENT', hash, salt, now]]);
          return jsonResponse({ status: 'ok', message: 'Password akun mahasiswa ' + nim + ' berhasil diperbarui.' });
        }
      }
      accSheet.appendRow([nim, nama, 'STUDENT', hash, salt, now]);
      return jsonResponse({ status: 'ok', message: 'Akun mahasiswa ' + nim + ' berhasil dibuat.' });
    }

    const sheet = getOrCreateSheet();

    if (action === 'create') {
      const id = body.id || Utilities.getUuid();
      const tugas = Number(body.tugas || 0);
      const kuis = Number(body.kuis || 0);
      const uts = Number(body.uts || 0);
      const uas = Number(body.uas || 0);
      const nilaiAkhir = computeFinal(tugas, kuis, uts, uas, body.wTugas, body.wKuis, body.wUts, body.wUas);
      const grade = computeGrade(nilaiAkhir, body.minA, body.minB, body.minC, body.minD);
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
      const kuis = Number(body.kuis || 0);
      const uts = Number(body.uts || 0);
      const uas = Number(body.uas || 0);
      const nilaiAkhir = computeFinal(tugas, kuis, uts, uas, body.wTugas, body.wKuis, body.wUts, body.wUas);
      const grade = computeGrade(nilaiAkhir, body.minA, body.minB, body.minC, body.minD);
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
