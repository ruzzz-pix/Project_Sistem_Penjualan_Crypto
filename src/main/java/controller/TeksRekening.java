package main.java.controller;

import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;

/*
 * Teks metode pembayaran untuk ditampilkan ke pembeli.
 * Dipakai tab Beli Crypto dan Histori Transaksi.
 */
public class TeksRekening {

    // teks di dialog pembayaran: rekening tujuan dan nominal yang harus ditransfer
    public static String instruksiBayar(PenjualanCrypto t) {
        Pembayaran rek = t.getPenjual().getRekening();
        String tujuan = rek == null ? "rekening belum diatur penjual"
                : rek.getBank() + " " + rek.getNomorRekening() + " a.n. " + rek.getAtasNama();
        return "Pesanan " + t.getInvoiceNo() + " dibuat.\n\nTransfer ke : " + tujuan
                + "\nNominal     : " + PenjualanCrypto.rupiah(t.hitungTotalPembayaran())
                + "\n\nSetelah transfer, masukkan ID transaksi transfer kamu:";
    }

    public static String dari(Penjual penjual) {
        if (penjual == null || penjual.getRekening() == null) {
            return "Metode pembayaran: belum diatur penjual.";
        }
        Pembayaran rek = penjual.getRekening();
        return "Metode pembayaran: transfer bank " + rek.getBank() + " " + rek.getNomorRekening()
                + " a.n. " + rek.getAtasNama() + ". Setelah transfer, admin yang memverifikasi dan mengirim aset.";
    }
}
