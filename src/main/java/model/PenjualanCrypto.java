package main.java.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/*
 * Class PenjualanCrypto
 * Satu transaksi penjualan: nyambungin penjual, customer, dan aset yang dipesan.
 * Statusnya berubah mengikuti proses pembelian. Implements Cetak.
 */
public class PenjualanCrypto implements Cetak {
    // status transaksi
    public static final String MENUNGGU_BAYAR = "MENUNGGU_BAYAR";
    public static final String MENUNGGU_VERIFIKASI = "MENUNGGU_VERIFIKASI";
    public static final String DIPROSES = "DIPROSES";
    public static final String SELESAI = "SELESAI";

    // tarif ini asumsi kami, bisa diganti kalau ada ketentuan lain
    private static final double TARIF_LAYANAN = 0.01;        // 1% dari total aset
    private static final double BIAYA_TEKNIS_TETAP = 5000;   // Rp5.000
    private static final double TARIF_PPH = 0.001;           // 0,1% dari total aset
    private static final Locale LOKAL = Locale.forLanguageTag("id-ID");

    // variables - private
    private int id;
    private final StringProperty invoiceNo = new SimpleStringProperty();
    private final StringProperty tanggalWaktu = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty buktiBayar = new SimpleStringProperty();
    private final StringProperty buktiKirim = new SimpleStringProperty();
    /** Association **/
    private ArrayList<AsetDigital> listAset;
    private Penjual penjual;
    private Customer customer;
    /****************/
    private double biayaLayanan;
    private double biayaTeknis;
    private double pph;

    // constructor - public
    public PenjualanCrypto(int id, String invoiceNo, String tanggalWaktu, Penjual penjual, Customer customer) {
        this();
        setId(id);
        setInvoiceNo(invoiceNo);
        setTanggalWaktu(tanggalWaktu);
        this.penjual = penjual;
        this.customer = customer;
    }

    public PenjualanCrypto() {
        listAset = new ArrayList<>();
        setStatus(MENUNGGU_BAYAR);
        setBuktiBayar("-");
        setBuktiKirim("-");
        biayaTeknis = BIAYA_TEKNIS_TETAP;
    }

    // setters - public
    public void setId(int id) {
        this.id = id;
    }

    public void setInvoiceNo(String invoiceNo) {
        this.invoiceNo.set(invoiceNo);
    }

    public void setTanggalWaktu(String tanggalWaktu) {
        this.tanggalWaktu.set(tanggalWaktu);
    }

    public void setStatus(String status) {
        this.status.set(status);
    }

    public void setBuktiBayar(String buktiBayar) {
        this.buktiBayar.set(buktiBayar);
    }

    public void setBuktiKirim(String buktiKirim) {
        this.buktiKirim.set(buktiKirim);
    }

    public void setPenjual(Penjual penjual) {
        this.penjual = penjual;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public void addAset(AsetDigital aset) {
        listAset.add(aset);
    }

    // getters - public
    public int getId() {
        return id;
    }

    public String getInvoiceNo() {
        return invoiceNo.get();
    }

    public String getTanggalWaktu() {
        return tanggalWaktu.get();
    }

    public String getStatus() {
        return status.get();
    }

    public String getBuktiBayar() {
        return buktiBayar.get();
    }

    public String getBuktiKirim() {
        return buktiKirim.get();
    }

    public Penjual getPenjual() {
        return penjual;
    }

    public Customer getCustomer() {
        return customer;
    }

    public ArrayList<AsetDigital> getListAset() {
        return listAset;
    }

    public double getBiayaLayanan() {
        return biayaLayanan;
    }

    public double getBiayaTeknis() {
        return biayaTeknis;
    }

    public double getPph() {
        return pph;
    }

    // property buat TableView
    public StringProperty invoiceNoProperty() {
        return invoiceNo;
    }

    public StringProperty tanggalWaktuProperty() {
        return tanggalWaktu;
    }

    public StringProperty statusProperty() {
        return status;
    }

    public StringProperty buktiBayarProperty() {
        return buktiBayar;
    }

    public StringProperty buktiKirimProperty() {
        return buktiKirim;
    }

    // hitung total
    public double hitungTotalAset() {
        double total = 0;
        for (AsetDigital aset : listAset) {
            total += aset.hitungNilaiAset();
        }
        return total;
    }

    public double hitungTotalPembayaran() {
        double totalAset = hitungTotalAset();
        biayaLayanan = totalAset * TARIF_LAYANAN;
        pph = totalAset * TARIF_PPH;
        return totalAset + biayaLayanan + biayaTeknis + pph;
    }

    // proses pembelian
    // ID transaksi bayar dicatat (admin menginputnya dari mutasi rekening)
    public void kirimBuktiBayar(String bukti) {
        setBuktiBayar(bukti);
        setStatus(MENUNGGU_VERIFIKASI);
    }

    // admin cek nominal yang masuk ke rekening, valid kalau sama dengan total
    public boolean verifikasiPembayaran(double nominalMasuk) {
        if (Math.round(nominalMasuk) == Math.round(hitungTotalPembayaran())) {
            setStatus(DIPROSES);
            return true;
        }
        setStatus(MENUNGGU_BAYAR);   // ditolak, customer harus kirim ulang
        setBuktiBayar("-");
        return false;
    }

    // admin kirim aset dan catat bukti pengirimannya
    public void kirimAset(String bukti) {
        setBuktiKirim(bukti);
        setStatus(SELESAI);
    }

    // cetak
    // tagihan + rekening tujuan transfer
    public String tagihan() {
        double total = hitungTotalPembayaran();
        String garis = "=".repeat(52);
        String putus = "-".repeat(52);
        StringBuilder sb = new StringBuilder();
        sb.append(garis).append("\n");
        sb.append("TAGIHAN ").append(getInvoiceNo()).append(" (").append(getStatus()).append(")\n");
        sb.append(putus).append("\n");
        sb.append(rincian(total));
        sb.append(putus).append("\n");
        Pembayaran rek = penjual.getRekening();
        sb.append("Transfer ke : ").append(rek.getBank()).append(" ").append(rek.getNomorRekening()).append("\n");
        sb.append("Atas nama   : ").append(rek.getAtasNama()).append("\n");
        sb.append("Nominal     : ").append(rupiah(total)).append("\n");
        sb.append(garis).append("\n");
        return sb.toString();
    }

    // dari interface Cetak, ini invoice akhirnya
    @Override
    public String struk() {
        double total = hitungTotalPembayaran();
        String garis = "=".repeat(52);
        String putus = "-".repeat(52);
        StringBuilder sb = new StringBuilder();
        sb.append(garis).append("\n");
        sb.append(TOKO).append("\n");
        sb.append(ALAMAT).append("\n");
        sb.append(garis).append("\n");
        sb.append("Invoice  : ").append(getInvoiceNo()).append("\n");
        sb.append("Tanggal  : ").append(getTanggalWaktu()).append("\n");
        sb.append("Penjual  : ").append(penjual.getNama()).append(" (").append(penjual.getPerusahaan()).append(")\n");
        sb.append("Customer : ").append(customer.getNama()).append("\n");
        sb.append(putus).append("\n");
        sb.append(rincian(total));
        sb.append(putus).append("\n");
        sb.append("ID transaksi bayar : ").append(getBuktiBayar()).append("\n");
        sb.append("Hash pengiriman    : ").append(getBuktiKirim()).append("\n");
        sb.append("Status             : ").append(getStatus()).append("\n");
        sb.append(garis).append("\n");
        return sb.toString();
    }

    private String rincian(double total) {
        StringBuilder sb = new StringBuilder();
        for (AsetDigital aset : listAset) {
            sb.append(aset.getNamaAset()).append("  ").append(angka(aset.getJumlahAset()))
              .append(" x ").append(rupiah(aset.getHargaPerUnit()))
              .append(" = ").append(rupiah(aset.hitungNilaiAset())).append("\n");
            // tiap aset dikirim ke wallet-nya sendiri, hash muncul setelah admin mengirim
            sb.append("     ke ").append(aset.getAlamatWallet());
            if (!"-".equals(aset.getHashKirim())) {
                sb.append("   hash ").append(aset.getHashKirim());
            }
            sb.append("\n");
        }
        sb.append("-".repeat(52)).append("\n");
        sb.append(String.format("%-20s %s%n", "Total Aset", rupiah(hitungTotalAset())));
        sb.append(String.format("%-20s %s%n", "Biaya Layanan", rupiah(biayaLayanan)));
        sb.append(String.format("%-20s %s%n", "Biaya Teknis", rupiah(biayaTeknis)));
        sb.append(String.format("%-20s %s%n", "PPh", rupiah(pph)));
        sb.append(String.format("%-20s %s%n", "TOTAL BAYAR", rupiah(total)));
        return sb.toString();
    }

    // tanggal dan waktu sekarang dalam format dd-MM-yyyy HH:mm
    public static String waktuSekarang() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"));
    }

    // format tampilan
    public static String rupiah(double nilai) {
        return String.format(LOKAL, "Rp%,.0f", nilai);
    }

    public static String angka(double nilai) {
        return String.format(LOKAL, "%,.8f", nilai).replaceAll(",?0+$", "");
    }
}
