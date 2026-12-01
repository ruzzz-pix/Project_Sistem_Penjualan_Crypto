package main.java.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.DataStore;
import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.Person;

/*
 * Controller tab Kelola Rekening (rekening_table.fxml).
 * Rekening ini nanti dipilih di data Penjual sebagai tujuan transfer.
 */
public class RekeningTableController extends BaseController {
    @FXML private TextField txtBank;
    @FXML private TextField txtNomor;
    @FXML private TextField txtAtasNama;
    @FXML private TableView<Pembayaran> tblRekening;
    @FXML private Label lblStatus;

    @FXML
    public void initialize() {
        tblRekening.setItems(DataStore.getDaftarRekening());
        tblRekening.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                txtBank.setText(baru.getBank());
                txtNomor.setText(baru.getNomorRekening());
                txtAtasNama.setText(baru.getAtasNama());
            } else {
                clearForm();
            }
        });
        perbaruiStatus();
    }

    private String teks(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private boolean formValid() {
        if (teks(txtBank).isEmpty() || teks(txtAtasNama).isEmpty()) {
            showWarning("Nama bank dan atas nama wajib diisi.");
            return false;
        }
        if (!teks(txtNomor).matches("\\d{6,20}")) {
            showWarning("Nomor rekening harus angka saja, 6 sampai 20 digit.");
            return false;
        }
        return true;
    }

    @FXML
    private void handleSubmit() {
        if (!formValid()) {
            return;
        }
        Pembayaran baru = new Pembayaran(DataStore.idRekeningBaru(), teks(txtBank), teks(txtNomor), teks(txtAtasNama));
        DataStore.getDaftarRekening().add(baru);
        showAlert("Berhasil", "Rekening " + baru + " ditambahkan.");
        clearForm();
        perbaruiStatus();
    }

    @FXML
    private void handleUpdate() {
        Pembayaran dipilih = tblRekening.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau diubah.");
            return;
        }
        if (!formValid() || !konfirmasi("Yakin mau mengubah rekening ini?")) {
            return;
        }
        dipilih.setBank(teks(txtBank));
        dipilih.setNomorRekening(teks(txtNomor));
        dipilih.setAtasNama(teks(txtAtasNama));
        tblRekening.refresh();
        showAlert("Berhasil", "Rekening berhasil diubah.");
        tblRekening.getSelectionModel().clearSelection();
    }

    @FXML
    private void handleDelete() {
        Pembayaran dipilih = tblRekening.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau dihapus.");
            return;
        }
        for (Person p : DataStore.getDaftarPihak()) {
            if (p instanceof Penjual && ((Penjual) p).getRekening() == dipilih) {
                showWarning("Rekening ini dipakai oleh penjual " + p.getNama() + ", jadi tidak bisa dihapus.");
                return;
            }
        }
        if (konfirmasi("Yakin mau menghapus rekening " + dipilih + "?")) {
            DataStore.getDaftarRekening().remove(dipilih);
            tblRekening.getSelectionModel().clearSelection();
            perbaruiStatus();
        }
    }

    @FXML
    private void handleBersihkan() {
        tblRekening.getSelectionModel().clearSelection();
        clearForm();
    }

    @Override
    protected void clearForm() {
        txtBank.clear();
        txtNomor.clear();
        txtAtasNama.clear();
    }

    private void perbaruiStatus() {
        lblStatus.setText("Data sementara di memori (belum database) | " + DataStore.getDaftarRekening().size() + " rekening");
    }
}
