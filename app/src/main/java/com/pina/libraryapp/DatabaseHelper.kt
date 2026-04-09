package com.pina.libraryapp

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "perpustakaan_v2.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        // 1. Tabel Buku
        db.execSQL("""
            CREATE TABLE buku (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                judul TEXT NOT NULL,
                pengarang TEXT NOT NULL,
                isbn TEXT UNIQUE,
                tahun INTEGER,
                stok INTEGER DEFAULT 1
            )
        """.trimIndent())

        // 2. Tabel Anggota
        db.execSQL("""
            CREATE TABLE anggota (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT NOT NULL,
                email TEXT UNIQUE NOT NULL,
                no_hp TEXT,
                tgl_daftar TEXT DEFAULT (date('now'))
            )
        """.trimIndent())

        // 3. Tabel Peminjaman
        db.execSQL("""
            CREATE TABLE peminjaman (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                buku_id INTEGER NOT NULL,
                anggota_id INTEGER NOT NULL,
                tgl_pinjam TEXT DEFAULT (date('now')),
                tgl_kembali TEXT,
                status TEXT DEFAULT 'dipinjam',
                FOREIGN KEY (buku_id) REFERENCES buku(id),
                FOREIGN KEY (anggota_id) REFERENCES anggota(id)
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        db.execSQL("DROP TABLE IF EXISTS peminjaman")
        db.execSQL("DROP TABLE IF EXISTS anggota")
        db.execSQL("DROP TABLE IF EXISTS buku")
        onCreate(db)
    }

    // --- CRUD BUKU ---
    fun insertBuku(judul: String, pengarang: String, isbn: String, tahun: Int, stok: Int): Long {
        val v = ContentValues().apply {
            put("judul", judul); put("pengarang", pengarang); put("isbn", isbn)
            put("tahun", tahun); put("stok", stok)
        }
        return writableDatabase.insert("buku", null, v)
    }

    fun getAllBuku(): Cursor = readableDatabase.rawQuery("SELECT * FROM buku", null)

    fun updateBuku(id: Int, judul: String, pengarang: String, isbn: String, tahun: Int, stok: Int): Int {
        val v = ContentValues().apply {
            put("judul", judul); put("pengarang", pengarang); put("isbn", isbn)
            put("tahun", tahun); put("stok", stok)
        }
        return writableDatabase.update("buku", v, "id=?", arrayOf(id.toString()))
    }

    fun deleteBuku(id: Int) = writableDatabase.delete("buku", "id=?", arrayOf(id.toString()))

    // --- CRUD ANGGOTA ---
    fun insertAnggota(nama: String, email: String, noHp: String): Long {
        val v = ContentValues().apply {
            put("nama", nama); put("email", email); put("no_hp", noHp)
        }
        return writableDatabase.insert("anggota", null, v)
    }

    fun getAllAnggota(): Cursor = readableDatabase.rawQuery("SELECT * FROM anggota", null)

    fun updateAnggota(id: Int, nama: String, email: String, noHp: String): Int {
        val v = ContentValues().apply {
            put("nama", nama); put("email", email); put("no_hp", noHp)
        }
        return writableDatabase.update("anggota", v, "id=?", arrayOf(id.toString()))
    }

    fun deleteAnggota(id: Int) = writableDatabase.delete("anggota", "id=?", arrayOf(id.toString()))

    // --- PROSES PEMINJAMAN (TRANSAKSI) ---
    fun prosesPeminjaman(bukuId: Int, anggotaId: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            // Cek stok buku
            val cursor = db.rawQuery("SELECT stok FROM buku WHERE id=?", arrayOf(bukuId.toString()))
            if (cursor.moveToFirst() && cursor.getInt(0) > 0) {
                cursor.close()
                val v = ContentValues().apply {
                    put("buku_id", bukuId); put("anggota_id", anggotaId)
                }
                db.insert("peminjaman", null, v)
                db.execSQL("UPDATE buku SET stok = stok - 1 WHERE id=?", arrayOf(bukuId))
                db.setTransactionSuccessful()
                true
            } else {
                cursor.close()
                false
            }
        } catch (e: Exception) { false } finally {
            db.endTransaction()
        }
    }

    // --- PENGEMBALIAN ---
    fun prosesPengembalian(peminjamanId: Int, bukuId: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.execSQL("UPDATE peminjaman SET status = 'kembali', tgl_kembali = date('now') WHERE id = ?", arrayOf(peminjamanId))
            db.execSQL("UPDATE buku SET stok = stok + 1 WHERE id = ?", arrayOf(bukuId))
            db.setTransactionSuccessful()
            true
        } catch (e: Exception) { false } finally {
            db.endTransaction()
        }
    }

    // --- DASHBOARD & LAPORAN ---
    fun getStats(): String {
        val db = readableDatabase
        val b = db.rawQuery("SELECT COUNT(*) FROM buku", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        val a = db.rawQuery("SELECT COUNT(*) FROM anggota", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        val p = db.rawQuery("SELECT COUNT(*) FROM peminjaman WHERE status='dipinjam'", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        val s = db.rawQuery("SELECT SUM(stok) FROM buku", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        return "Total Buku: $b\nTotal Anggota: $a\nSedang Dipinjam: $p\nStok Tersedia: $s"
    }

    fun getLaporanPeminjaman(): String {
        val sql = """
            SELECT p.id, b.judul, a.nama, p.tgl_pinjam
            FROM peminjaman p
            JOIN buku b ON p.buku_id = b.id
            JOIN anggota a ON p.anggota_id = a.id
            WHERE p.status = 'dipinjam'
        """
        val cursor = readableDatabase.rawQuery(sql, null)
        val sb = StringBuilder()
        while (cursor.moveToNext()) {
            sb.append("ID: ${cursor.getInt(0)} | ${cursor.getString(2)}\n")
            sb.append("Buku: ${cursor.getString(1)}\n")
            sb.append("Tgl: ${cursor.getString(3)}\n\n")
        }
        cursor.close()
        return if (sb.isEmpty()) "Tidak ada pinjaman aktif" else sb.toString()
    }
}
