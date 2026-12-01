package main.java.controller;

import java.sql.SQLException;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.DemoStore;
import main.java.database.PenjualanCryptoDAO;
import main.java.model.AsetDigital;
import main.java.model.PenjualanCrypto;

/*
 * Controller tab Histori Transaksi (histori_transaksi.fxml), sisi pembeli.
 * Semua transaksi langsung tampil. Kolom cari menyaring berdasarkan ID invoice,
 * berguna kalau datanya sudah banyak.
 * Di sini pembeli juga bisa mengisi ID transaksi untuk pesanan yang belum dibayar.
 * Verifikasi dan pengiriman aset dikerjakan admin.
 */
public class HistoriTransaksiController extends BaseController {
    @FXML private TextField txtCari;
    @FXML private Label lblRekening;
    @FXML private Label lblStatus;
    @FXML private TableView<PenjualanCrypto> tblHistori;
    @FXML private TableColumn<PenjualanCrypto, String> colCustomer;
    @FXML private TableColumn<PenjualanCrypto, String> colAset;
    @FXML private TableColumn<PenjualanCrypto, String> colTotal;

    private final ObservableList<PenjualanCrypto> data = FXCollections.observableArrayList();
    private final FilteredList<PenjualanCrypto> tampil = new FilteredList<>(data, t -> true);
    private final PenjualanCryptoDAO penjualanDAO = new PenjualanCryptoDAO();

    @FXML
    public void initialize() {
        colAset.setCellValueFactory(c -> {
            StringBuilder sb = new StringBuilder();
            for (AsetDigital a : c.getValue().getListAset()) {
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(a.getNamaAset()).append(" ").append(PenjualanCrypto.angka(a.getJumlahAset()));
            }
            return new ReadOnlyStringWrapper(sb.toString());
        });
        colTotal.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                PenjualanCrypto.rupiah(c.getValue().hitungTotalPembayaran())));
        colCustomer.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCustomer().getNama()));
        tblHistori.setItems(tampil);
        tampilkanRekening();

        // tabel ikut menyaring setiap kali teks cari berubah
        txtCari.textProperty().addListener((obs, lama, baru) -> saring(baru));
        muatSemua();
    }

    private void tampilkanRekening() {
        try {
            lblRekening.setText(TeksRekening.dari(Sesi.penjualToko()));
        } catch (SQLException e) {
            lblRekening.setText("");
        }
    }

    private void muatSemua() {
        try {
            data.setAll(penjualanDAO.findAll());
            saring(txtCari.getText());
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    // cocok kalau ID invoice mengandung teks yang diketik, huruf besar kecil tidak dibedakan
    private void saring(String teks) {
        String kunci = teks == null ? "" : teks.trim().toLowerCase();
        tampil.setPredicate(t -> kunci.isEmpty() || t.getInvoiceNo().toLowerCase().contains(kunci));
        if (kunci.isEmpty()) {
            lblStatus.setText(DemoStore.statusTerhubung() + " (" + data.size() + " transaksi)");
        } else {
            lblStatus.setText(tampil.size() + " dari " + data.size() + " transaksi cocok dengan \"" + teks.trim() + "\"");
        }
    }

    @FXML
    private void handleTampilSemua() {
        txtCari.clear();
        muatSemua();
    }

    private PenjualanCrypto transaksiDipilih() {
        PenjualanCrypto t = tblHistori.getSelectionModel().getSelectedItem();
        if (t == null) {
            showWarning("Pilih dulu transaksi di tabel.");
        }
        return t;
    }

    @FXML
    private void handleLihatTagihan() {
        PenjualanCrypto t = transaksiDipilih();
        if (t != null) {
            tampilkanDokumen("Tagihan " + t.getInvoiceNo(), t.tagihan());
        }
    }

    // untuk pesanan yang tadi dibatalkan di dialog pembayaran. Setelah diisi status MENUNGGU_VERIFIKASI.
    @FXML
    private void handleBayar() {
        PenjualanCrypto t = transaksiDipilih();
        if (t == null) {
            return;
        }
        if (!t.getStatus().equals(PenjualanCrypto.MENUNGGU_BAYAR)) {
            showWarning("ID transaksi bayar hanya bisa diisi saat menunggu pembayaran.\nStatus "
                    + t.getInvoiceNo() + " sekarang: " + t.getStatus());
            return;
        }
        String bukti = mintaInput("Pembayaran " + t.getInvoiceNo(), TeksRekening.instruksiBayar(t));
        if (bukti == null) {
            return;
        }
        t.kirimBuktiBayar(bukti);
        try {
            penjualanDAO.updateStatus(t);
        } catch (SQLException e) {
            showError("Gagal menyimpan status", e.getMessage());
        }
        tblHistori.refresh();
        showAlert("Menunggu verifikasi", "ID transaksi tersimpan. Status sekarang MENUNGGU_VERIFIKASI.");
    }

    @FXML
    private void handleLihatInvoice() {
        PenjualanCrypto t = transaksiDipilih();
        if (t == null) {
            return;
        }
        if (!t.getStatus().equals(PenjualanCrypto.SELESAI)) {
            showWarning("Invoice final tersedia setelah aset dikirim (status SELESAI).\n"
                    + "Sebelum itu, pakai tombol Lihat Tagihan.\nStatus " + t.getInvoiceNo() + " sekarang: " + t.getStatus());
            return;
        }
        tampilkanDokumen("Invoice " + t.getInvoiceNo(), t.struk());
    }

    @Override
    protected void clearForm() {
        txtCari.clear();
    }
}
