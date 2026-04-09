package com.pina.libraryapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = DatabaseHelper(this)

        // UI References - Buku
        val etJudul = findViewById<EditText>(R.id.etJudul)
        val etPengarang = findViewById<EditText>(R.id.etPengarang)
        val etISBN = findViewById<EditText>(R.id.etISBN)
        val etTahun = findViewById<EditText>(R.id.etTahun)
        val etStok = findViewById<EditText>(R.id.etStok)
        val btnSimpanBuku = findViewById<Button>(R.id.btnSimpanBuku)

        // UI References - Anggota
        val etNama = findViewById<EditText>(R.id.etNamaAnggota)
        val etEmail = findViewById<EditText>(R.id.etEmailAnggota)
        val etNoHp = findViewById<EditText>(R.id.etNoHp)
        val btnSimpanAnggota = findViewById<Button>(R.id.btnSimpanAnggota)

        // UI References - Actions
        val btnPinjam = findViewById<Button>(R.id.btnPinjamBuku)
        val btnDashboard = findViewById<Button>(R.id.btnDashboard)
        val btnLaporan = findViewById<Button>(R.id.btnLaporan)

        // 1. Tambah Buku
        btnSimpanBuku.setOnClickListener {
            val judul = etJudul.text.toString()
            val pengarang = etPengarang.text.toString()
            val isbn = etISBN.text.toString()
            val tahun = etTahun.text.toString().toIntOrNull() ?: 0
            val stok = etStok.text.toString().toIntOrNull() ?: 1

            if (judul.isNotEmpty() && pengarang.isNotEmpty()) {
                val id = dbHelper.insertBuku(judul, pengarang, isbn, tahun, stok)
                if (id != -1L) {
                    Toast.makeText(this, "Buku berhasil disimpan (ID: $id)", Toast.LENGTH_SHORT).show()
                    clearFields(etJudul, etPengarang, etISBN, etTahun, etStok)
                }
            } else {
                Toast.makeText(this, "Judul dan Pengarang wajib diisi", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. Tambah Anggota
        btnSimpanAnggota.setOnClickListener {
            val nama = etNama.text.toString()
            val email = etEmail.text.toString()
            val noHp = etNoHp.text.toString()

            if (nama.isNotEmpty() && email.isNotEmpty()) {
                val id = dbHelper.insertAnggota(nama, email, noHp)
                if (id != -1L) {
                    Toast.makeText(this, "Anggota berhasil didaftarkan (ID: $id)", Toast.LENGTH_SHORT).show()
                    clearFields(etNama, etEmail, etNoHp)
                } else {
                    Toast.makeText(this, "Gagal daftar (Email mungkin sudah ada)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 3. Proses Peminjaman (Contoh ID 1 meminjam Buku 1)
        btnPinjam.setOnClickListener {
            // Untuk demo, kita coba pinjam Buku ID 1 oleh Anggota ID 1
            val sukses = dbHelper.prosesPeminjaman(1, 1)
            if (sukses) {
                showDialog("Berhasil", "Buku ID 1 dipinjam oleh Anggota ID 1.\nStok buku berkurang.")
            } else {
                showDialog("Gagal", "Pastikan ID Buku 1 & Anggota 1 ada, dan stok tersedia.")
            }
        }

        // 5. Dashboard Statistik
        btnDashboard.setOnClickListener {
            val stats = dbHelper.getStats()
            showDialog("Dashboard Statistik", stats)
        }

        // 6. Laporan JOIN
        btnLaporan.setOnClickListener {
            val laporan = dbHelper.getLaporanPeminjaman()
            showDialog("Laporan Peminjaman Aktif", laporan)
        }
    }

    private fun clearFields(vararg editTexts: EditText) {
        for (et in editTexts) et.text.clear()
    }

    private fun showDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Tutup", null)
            .show()
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}
