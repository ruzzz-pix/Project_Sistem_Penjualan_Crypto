# Cara membuat tabel crypto_db manual di pgAdmin

Isi tiap kotak di bawah persis seperti yang tertulis. Nama constraint sengaja tanpa titik dan sama dengan yang ada di `crypto_db.sql`.

Kalau malas klik satu-satu, buka Query Tool di `crypto_db`, tempel isi `crypto_db.sql`, lalu jalankan. Hasilnya sama persis dengan panduan ini.

## Urutan membuat tabel

Foreign Key hanya bisa menunjuk tabel yang sudah ada, jadi urutannya tidak boleh dibalik.

1. person
2. pembayaran
3. customer
4. penjual
5. aset_digital
6. penjualan_crypto
7. detail_penjualan

## Langkah dasar tiap tabel

1. Klik kanan **Tables**, pilih **Create**, lalu **Table**.
2. Tab **General**: isi Name. Owner pilih user kamu.
3. Tab **Columns**: tekan tombol + untuk tiap kolom, isi Name, Data type, Length. Centang **Not NULL** dan **Primary key** sesuai tabel.
4. Kolom `id` yang auto increment: tekan ikon pensil di baris kolomnya, buka tab **Constraints**, pilih **Identity: BY DEFAULT**. Jangan ALWAYS, karena data contoh mengisi id manual.
5. Tab **Constraints** di dialog tabel dipakai untuk Foreign Key, Unique, dan Check. Caranya ada di bawah.
6. Tekan **Save**.

## Cara mengisi Foreign Key (dialog yang bikin bingung)

Buka tab **Constraints**, lalu sub-tab **Foreign Key**, tekan tombol **+**. Baris baru muncul. Tekan ikon pensil di baris itu. Ada empat sub-tab di bawahnya.

**General**
- Name: isi nama constraint, misalnya `fk_pembayaran_penjual`.

**Columns** (di sini sumber error "Please specify columns for Foreign Key")
1. Local column: pilih kolom di tabel yang sedang dibuat, misalnya `rekening_id`.
2. References: pilih tabel tujuan, misalnya `public.pembayaran`.
3. Referencing: pilih kolom di tabel tujuan, misalnya `id`.
4. **Tekan tombol Add.** Pasangan kolom baru tersimpan setelah tombol ini ditekan, dan satu baris muncul di daftar di bawahnya. Kalau tidak ditekan, pgAdmin menganggap kolom belum diisi.

**Definition**
- Biarkan bawaannya. Match type SIMPLE, tidak Deferrable.

**Action** (di sini cascade ditentukan)
- On update: `NO ACTION`.
- On delete: lihat tabel di bawah. Ini satu-satunya kotak yang isinya berbeda untuk tiap Foreign Key.

Setelah itu tekan Save di dialog tabel.

## Isi setiap Foreign Key

| Di tabel | Name | Local column | References | Referencing | On delete |
|---|---|---|---|---|---|
| customer | fk_person_customer | customer_id | public.person | id | CASCADE |
| penjual | fk_person_penjual | penjual_id | public.person | id | CASCADE |
| penjual | fk_pembayaran_penjual | rekening_id | public.pembayaran | id | SET NULL |
| aset_digital | fk_penjual_aset | penjual_id | public.penjual | penjual_id | CASCADE |
| penjualan_crypto | fk_penjual_penjualan | penjual_id | public.penjual | penjual_id | RESTRICT |
| penjualan_crypto | fk_customer_penjualan | customer_id | public.customer | customer_id | RESTRICT |
| detail_penjualan | fk_penjualan_detail | penjualan_id | public.penjualan_crypto | id | CASCADE |
| detail_penjualan | fk_aset_detail | aset_id | public.aset_digital | id | SET NULL |

## Arti On delete, dengan contoh dari proyek ini

**CASCADE**: induk dihapus, anaknya ikut terhapus.
- Hapus satu baris `person` Andi, maka baris `customer` miliknya ikut hilang.
- Hapus satu transaksi di `penjualan_crypto`, maka semua baris `detail_penjualan` miliknya ikut hilang.
- Hapus penjual, maka aset di katalognya ikut hilang.

**SET NULL**: induk dihapus, kolom FK di anak dikosongkan, barisnya tetap ada.
- Hapus rekening di `pembayaran`, maka `penjual.rekening_id` jadi kosong dan penjualnya tetap ada.
- Hapus aset dari katalog, maka `detail_penjualan.aset_id` jadi kosong. Riwayat transaksinya aman karena `nama_aset` dan `harga_per_unit` tersimpan sendiri di tabel detail.
- Syaratnya, kolom FK-nya harus boleh NULL. Jadi `rekening_id` dan `aset_id` tidak boleh dicentang Not NULL.

**RESTRICT**: induk tidak boleh dihapus selama masih dipakai.
- Customer atau penjual yang sudah punya transaksi ditolak saat dihapus. Ini menjaga riwayat penjualan supaya tidak hilang diam-diam.

**ON UPDATE NO ACTION**: id tidak pernah diubah, jadi kotak ini tidak berpengaruh.

## Isi kolom tiap tabel

**1. person**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| id | integer | Ya | Primary key, identity BY DEFAULT |
| kode | varchar(20) | Ya | Unique (`uq_person_kode`) |
| nama | varchar(50) | Ya | |
| peran | varchar(10) | Ya | Check: `peran IN ('Customer','Penjual')` |

**2. pembayaran**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| id | integer | Ya | Primary key, identity BY DEFAULT |
| bank | varchar(30) | Ya | |
| nomor_rekening | varchar(20) | Ya | |
| atas_nama | varchar(50) | Ya | |

**3. customer**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| customer_id | integer | Ya | Primary key sekaligus Foreign Key ke person.id. Bukan identity. |
| alamat_wallet | varchar(100) | Ya | |

**4. penjual**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| penjual_id | integer | Ya | Primary key sekaligus Foreign Key ke person.id. Bukan identity. |
| perusahaan | varchar(50) | Tidak | |
| username | varchar(50) | Ya | Unique |
| password | varchar(64) | Ya | |
| rekening_id | integer | Tidak | Foreign Key ke pembayaran.id |

**5. aset_digital**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| id | integer | Ya | Primary key, identity BY DEFAULT |
| nama_aset | varchar(20) | Ya | |
| jumlah_aset | numeric(20,8) | Ya | Check: `jumlah_aset >= 0` (ini stok) |
| harga_per_unit | numeric(20,2) | Ya | Check: `harga_per_unit > 0` |
| penjual_id | integer | Ya | Foreign Key ke penjual.penjual_id |

Tambahan: Unique di dua kolom sekaligus. Di tab Constraints, sub-tab Unique, name `uq_aset_penjual`, di tab Columns pilih `penjual_id` lalu `nama_aset` (tekan Add untuk masing-masing). Fungsinya mencegah satu penjual punya dua aset dengan nama sama.

**6. penjualan_crypto**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| id | integer | Ya | Primary key, identity BY DEFAULT |
| invoice_no | varchar(20) | Ya | Unique |
| tanggal_waktu | timestamp without time zone | Ya | Default `now()` |
| status | varchar(25) | Ya | Default `'MENUNGGU_BAYAR'` |
| bukti_bayar | varchar(100) | Ya | Default `'-'` |
| bukti_kirim | varchar(150) | Ya | Default `'-'` |
| penjual_id | integer | Ya | Foreign Key ke penjual.penjual_id |
| customer_id | integer | Ya | Foreign Key ke customer.customer_id |

**7. detail_penjualan**

| Kolom | Tipe | Not NULL | Kunci atau aturan |
|---|---|---|---|
| id | integer | Ya | Primary key, identity BY DEFAULT |
| penjualan_id | integer | Ya | Foreign Key ke penjualan_crypto.id |
| aset_id | integer | Tidak | Foreign Key ke aset_digital.id |
| nama_aset | varchar(20) | Ya | |
| jumlah | numeric(20,8) | Ya | Check: `jumlah > 0` |
| harga_per_unit | numeric(20,2) | Ya | |
| alamat_wallet | varchar(100) | Ya | Default `'-'`, wallet tujuan aset ini |
| hash_kirim | varchar(150) | Ya | Default `'-'`, hash pengiriman aset ini |

Wallet dan hash disimpan per baris karena satu transaksi bisa berisi aset dari jaringan berbeda (misalnya BTC dan ETH), dan tiap aset dikirim terpisah.

Kolom yang boleh kosong hanya tiga: `penjual.perusahaan`, `penjual.rekening_id`, dan `detail_penjualan.aset_id`.

## Setelah semua tabel jadi

1. Jalankan bagian DATA CONTOH di `crypto_db.sql` sampai baris `setval`. Baris `setval` wajib ikut supaya id berikutnya melanjutkan dari id terakhir.
2. Jalankan 2 baris GRANT ke user PostgreSQL kamu.
3. Isi USER dan PASSWORD di `PostgreSQLConnection.java`, lalu ubah `AKTIF` di `DemoStore.java` jadi `false`.
