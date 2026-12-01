package main.java.controller;

import java.sql.SQLException;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import main.java.database.DemoStore;
import main.java.database.PersonDAO;
import main.java.model.Pembayaran;
import main.java.model.Penjual;

/*
 * Controller tab Profil Toko (profil_toko.fxml), sisi admin.
 * Toko cuma punya satu penjual, jadi tidak ada daftar orang yang dikelola.
 * Admin mengubah data dirinya dan rekening pembayaran yang dilihat pembeli.
 */
public class ProfilTokoController extends BaseController {
    @FXML private Label lblKode;
    @FXML private TextField txtNama;
    @FXML private TextField txtPerusahaan;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private TextField txtBank;
    @FXML private TextField txtNomorRekening;
    @FXML private TextField txtAtasNama;
    @FXML private Label lblStatus;

    private final PersonDAO personDAO = new PersonDAO();

    @FXML
    public void initialize() {
        isiForm();
        lblStatus.setText(DemoStore.statusTerhubung());
    }

    // form diisi dari penjual yang sedang login
    private void isiForm() {
        Penjual p = Sesi.getPenjualAktif();
        lblKode.setText(p.getKode());
        txtNama.setText(p.getNama());
        txtPerusahaan.setText(p.getPerusahaan());
        txtUsername.setText(p.getUsername());
        txtPassword.setText(p.getPassword());
        Pembayaran r = p.getRekening();
        txtBank.setText(r == null ? "" : r.getBank());
        txtNomorRekening.setText(r == null ? "" : r.getNomorRekening());
        txtAtasNama.setText(r == null ? "" : r.getAtasNama());
    }

    private String teks(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    @FXML
    private void handleSimpan() {
        Penjual aktif = Sesi.getPenjualAktif();
        if (teks(txtBank).isEmpty() || teks(txtAtasNama).isEmpty() || !teks(txtNomorRekening).matches("\\d{6,20}")) {
            showWarning("Data rekening belum benar.\nBank dan atas nama wajib diisi, nomor rekening angka saja (6 sampai 20 digit).");
            return;
        }
        // id rekening lama dipakai lagi, jadi barisnya diubah dan tidak bertambah
        int idRekening = aktif.getRekening() == null ? 0 : aktif.getRekening().getId();
        Pembayaran rekening = new Pembayaran(idRekening, teks(txtBank), teks(txtNomorRekening), teks(txtAtasNama));
        Penjual form = new Penjual(aktif.getId(), aktif.getKode(), teks(txtNama), teks(txtPerusahaan), rekening);
        form.signUp(teks(txtUsername), txtPassword.getText());
        if (!form.validate()) {
            showWarning("Data belum valid.\nNama wajib diisi, username minimal 4 karakter tanpa spasi, "
                    + "dan password minimal 6 karakter.");
            return;
        }
        if (!konfirmasi("Simpan perubahan profil toko?")) {
            return;
        }
        try {
            personDAO.update(form);
        } catch (SQLException e) {
            showError("Gagal menyimpan", e.getMessage());
            e.printStackTrace();
            return;
        }
        // objek sesi diubah di tempat supaya katalog yang sudah dimuat tidak hilang
        aktif.setNama(form.getNama());
        aktif.setPerusahaan(form.getPerusahaan());
        aktif.setRekening(form.getRekening());
        aktif.signUp(form.getUsername(), form.getPassword());
        Sesi.muatUlangToko();
        showAlert("Berhasil", "Profil toko disimpan. Rekening baru langsung tampil di jendela pembeli.");
    }

    @FXML
    private void handleBatal() {
        clearForm();
    }

    // batal = kembalikan isi form ke data yang tersimpan
    @Override
    protected void clearForm() {
        isiForm();
    }
}
