-- =====================================================================
-- Tambahan untuk database yang SUDAH ADA isinya (pembelian lebih dari 1 aset).
-- Jalankan di pgAdmin 4: klik kanan database proyek > Query Tool >
-- buka/paste file ini > Execute (F5). Aman dijalankan lebih dari sekali.
--
-- BTC, ETH, dan lainnya beda jaringan, jadi alamat wallet dan hash pengiriman
-- disimpan per aset di detail_penjualan, bukan satu untuk seluruh transaksi.
-- Kalau mulai dari database kosong, cukup jalankan crypto_db.sql.
-- =====================================================================

ALTER TABLE public.detail_penjualan
    ADD COLUMN IF NOT EXISTS alamat_wallet varchar(100) NOT NULL DEFAULT '-';
ALTER TABLE public.detail_penjualan
    ADD COLUMN IF NOT EXISTS hash_kirim varchar(150) NOT NULL DEFAULT '-';

-- transaksi lama: wallet tujuan diisi dari wallet customer-nya,
-- dan hash diisi dari bukti_kirim transaksi yang sudah dikirim
UPDATE public.detail_penjualan d
SET alamat_wallet = c.alamat_wallet
FROM public.penjualan_crypto p
JOIN public.customer c ON c.customer_id = p.customer_id
WHERE d.penjualan_id = p.id AND d.alamat_wallet = '-';

UPDATE public.detail_penjualan d
SET hash_kirim = p.bukti_kirim
FROM public.penjualan_crypto p
WHERE d.penjualan_id = p.id AND d.hash_kirim = '-' AND p.bukti_kirim <> '-';
