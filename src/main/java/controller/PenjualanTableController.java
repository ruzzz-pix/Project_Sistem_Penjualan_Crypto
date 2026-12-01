package main.java.controller;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import main.java.database.DemoStore;
import main.java.database.AsetDigitalDAO;
import main.java.database.PenjualanCryptoDAO;
import main.java.model.AsetDigital;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;

/*
 * Controller tab Manage Penjualan (penjualan_table.fxml), sisi admin.
 * Pesanan dibuat pembeli di tab Beli Crypto dan ID transaksi bayar juga diisi pembeli.
 * Admin di sini memproses transaksi yang dipilih:
 * MENUNGGU_VERIFIKASI -> DIPROSES -> SELESAI
 */
public class PenjualanTableController extends BaseController {
    // daftar transaksi
    @FXML private TableView<PenjualanCrypto> tblTransaksi;
    @FXML private TableColumn<PenjualanCrypto, String> colCustomer;
    @FXML private TableColumn<PenjualanCrypto, String> colTotal;
    @FXML private Label lblDipilih;
    @FXML private Label lblStatus;

    private final ObservableList<PenjualanCrypto> data = FXCollections.observableArrayList();

    private final AsetDigitalDAO asetDAO = new AsetDigitalDAO();
    private final PenjualanCryptoDAO penjualanDAO = new PenjualanCryptoDAO();

    @FXML
    public void initialize() {
        colCustomer.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCustomer().getNama()));
        colTotal.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                PenjualanCrypto.rupiah(c.getValue().hitungTotalPembayaran())));
        tblTransaksi.setItems(data);
        tblTransaksi.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> tampilkanDipilih(baru));

        muatSemua();
        tampilkanDipilih(null);
    }

    // ---------- ambil data dari database ----------

    private void muatSemua() {
        try {
            muatKatalog();
            data.setAll(penjualanDAO.findAll());
            lblStatus.setText(DemoStore.statusTerhubung() + " (" + data.size() + " transaksi)");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void muatKatalog() throws SQLException {
        Penjual penjual = Sesi.getPenjualAktif();
        penjual.getKatalog().setAll(asetDAO.findByPenjual(penjual.getId()));
    }

    @FXML
    private void handleMuatUlang() {
        muatSemua();
    }

    // tab ini tidak punya form isian, jadi cukup kosongkan pilihan tabel
    @Override
    protected void clearForm() {
        tblTransaksi.getSelectionModel().clearSelection();
    }

    // ---------- proses transaksi ----------

    private PenjualanCrypto transaksiDipilih() {
        PenjualanCrypto t = tblTransaksi.getSelectionModel().getSelectedItem();
        if (t == null) {
            showWarning("Pilih dulu transaksi di tabel bawah.");
        }
        return t;
    }

    private boolean cekStatus(PenjualanCrypto t, String statusWajib, String pesan) {
        if (!t.getStatus().equals(statusWajib)) {
            showWarning(pesan + "\nStatus " + t.getInvoiceNo() + " sekarang: " + t.getStatus());
            return false;
        }
        return true;
    }

    private void tampilkanDipilih(PenjualanCrypto t) {
        if (t == null) {
            lblDipilih.setText("Belum ada transaksi yang dipilih.");
            return;
        }
        lblDipilih.setText(t.getInvoiceNo() + " | " + t.getCustomer().getNama()
                + "\nTotal " + PenjualanCrypto.rupiah(t.hitungTotalPembayaran())
                + "\nStatus: " + t.getStatus());
    }

    // simpan perubahan status ke database, kalau gagal tabel dimuat ulang
    private void simpanStatus(PenjualanCrypto t) {
        try {
            penjualanDAO.updateStatus(t);
        } catch (SQLException e) {
            showError("Gagal menyimpan status", e.getMessage());
            muatSemua();
        }
        tampilkanDipilih(t);
    }

    @FXML
    private void handleLihatTagihan() {
        PenjualanCrypto t = transaksiDipilih();
        if (t != null) {
            tampilkanDokumen("Tagihan " + t.getInvoiceNo(), t.tagihan());
        }
    }

    @FXML
    private void handleVerifikasi() {
        PenjualanCrypto t = transaksiDipilih();
        if (t == null || !cekStatus(t, PenjualanCrypto.MENUNGGU_VERIFIKASI, "Pembeli belum mengisi ID transaksi bayar.")) {
            return;
        }
        String input = mintaInput("Verifikasi Pembayaran",
                "Nominal yang masuk di mutasi rekening\n(tagihan " + PenjualanCrypto.rupiah(t.hitungTotalPembayaran()) + "):");
        if (input == null) {
            return;
        }
        double nominal;
        try {
            nominal = parseAngka(input);
        } catch (NumberFormatException e) {
            showWarning("Salah input! Nominal harus angka tanpa titik ribuan, contoh 859355000.");
            return;
        }
        boolean valid = t.verifikasiPembayaran(nominal);
        simpanStatus(t);
        if (valid) {
            showAlert("Pembayaran VALID", "Nominal sesuai. Status sekarang DIPROSES, aset siap dikirim.");
        } else {
            showWarning("Pembayaran DITOLAK. Nominal tidak sama dengan tagihan.\n"
                    + "Status kembali MENUNGGU_BAYAR dan pembeli perlu mengisi ulang ID transaksi di Histori Transaksi.");
        }
    }

    @FXML
    private void handleKirimAset() {
        PenjualanCrypto t = transaksiDipilih();
        if (t == null || !cekStatus(t, PenjualanCrypto.DIPROSES, "Aset hanya bisa dikirim setelah pembayaran valid.")) {
            return;
        }
        // Tiap aset dikirim terpisah ke wallet-nya sendiri (beda jaringan), jadi hash diminta satu per satu.
        // Hash disimpan dulu di daftar sementara. Kalau admin membatalkan di tengah, belum ada yang berubah.
        List<AsetDigital> items = t.getListAset();
        List<String> hashes = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            AsetDigital item = items.get(i);
            String hash = mintaInput("Kirim Aset (" + (i + 1) + " dari " + items.size() + ")",
                    "Kirim " + PenjualanCrypto.angka(item.getJumlahAset()) + " " + item.getNamaAset()
                    + " ke " + item.getAlamatWallet() + "\nHash pengiriman:");
            if (hash == null) {
                return;
            }
            hashes.add(hash);
        }
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setHashKirim(hashes.get(i));
        }
        // ringkasan di kolom bukti_kirim transaksi (rinciannya ada per aset)
        String ringkasan = String.join(", ", hashes);
        if (ringkasan.length() > 150) {
            ringkasan = hashes.size() + " hash, lihat rincian per aset";
        }
        try {
            // stok dikurangi, hash tiap aset disimpan, dan status diubah dalam satu transaksi database
            if (!penjualanDAO.kirimAset(t, ringkasan)) {
                for (AsetDigital item : items) {
                    item.setHashKirim("-");
                }
                showWarning("Stok salah satu aset tidak cukup di katalog. Pengiriman dibatalkan.");
                return;
            }
            t.kirimAset(ringkasan);
            muatKatalog();
            tampilkanDipilih(t);
            tampilkanDokumen("Invoice " + t.getInvoiceNo(), t.struk());
        } catch (SQLException e) {
            showError("Gagal mengirim aset", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLihatInvoice() {
        PenjualanCrypto t = transaksiDipilih();
        if (t != null) {
            tampilkanDokumen("Invoice " + t.getInvoiceNo(), t.struk());
        }
    }

    @FXML
    private void handleHapusTransaksi() {
        PenjualanCrypto t = transaksiDipilih();
        if (t == null || !konfirmasi("Yakin mau menghapus transaksi " + t.getInvoiceNo() + "?")) {
            return;
        }
        try {
            penjualanDAO.delete(t.getId());
            data.remove(t);
            tblTransaksi.getSelectionModel().clearSelection();
        } catch (SQLException e) {
            showError("Gagal menghapus", e.getMessage());
            e.printStackTrace();
        }
    }
}
