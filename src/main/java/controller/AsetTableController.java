package main.java.controller;

import java.sql.SQLException;

import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.DemoStore;
import main.java.database.AsetDigitalDAO;
import main.java.model.AsetDigital;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;

/*
 * Controller tab Manage Product (aset_table.fxml).
 * Yang dikelola adalah katalog milik penjual yang login
 * (association Penjual 1 - 1..* AsetDigital).
 */
public class AsetTableController extends BaseController {
    @FXML private TextField txtNama;
    @FXML private TextField txtHarga;
    @FXML private TextField txtStok;
    @FXML private TableView<AsetDigital> tblAset;
    @FXML private TableColumn<AsetDigital, String> colHarga;
    @FXML private TableColumn<AsetDigital, String> colStok;
    @FXML private TableColumn<AsetDigital, String> colNilai;
    @FXML private Label lblPemilik;
    @FXML private Label lblStatus;

    private final AsetDigitalDAO asetDAO = new AsetDigitalDAO();

    @FXML
    public void initialize() {
        Penjual penjual = Sesi.getPenjualAktif();
        lblPemilik.setText("Katalog milik: " + penjual.getNama() + " (" + penjual.getPerusahaan() + ")");

        // binding: kalau harga/stok berubah, isi tabel ikut berubah
        colHarga.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> PenjualanCrypto.rupiah(c.getValue().getHargaPerUnit()), c.getValue().hargaPerUnitProperty()));
        colStok.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> PenjualanCrypto.angka(c.getValue().getJumlahAset()), c.getValue().jumlahAsetProperty()));
        colNilai.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> PenjualanCrypto.rupiah(c.getValue().hitungNilaiAset()),
                c.getValue().hargaPerUnitProperty(), c.getValue().jumlahAsetProperty()));

        // tabel memakai list katalog milik penjual, sama dengan yang dipakai tab penjualan
        tblAset.setItems(penjual.getKatalog());
        tblAset.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                txtNama.setText(baru.getNamaAset());
                txtHarga.setText(String.valueOf((long) baru.getHargaPerUnit()));
                txtStok.setText(PenjualanCrypto.angka(baru.getJumlahAset()));
            } else {
                clearForm();
            }
        });
        muatData();
    }

    private void muatData() {
        Penjual penjual = Sesi.getPenjualAktif();
        try {
            penjual.getKatalog().setAll(asetDAO.findByPenjual(penjual.getId()));
            lblStatus.setText(DemoStore.statusTerhubung() + " (" + penjual.getKatalog().size() + " aset)");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    // baca form jadi objek AsetDigital, null kalau ada input yang salah
    private AsetDigital bacaForm() {
        String nama = txtNama.getText() == null ? "" : txtNama.getText().trim().toUpperCase();
        if (nama.isEmpty()) {
            showWarning("Nama aset wajib diisi.");
            return null;
        }
        try {
            double harga = parseAngka(txtHarga.getText());
            double stok = parseAngka(txtStok.getText());
            if (harga <= 0 || stok < 0) {
                showWarning("Harga harus lebih dari 0 dan stok tidak boleh negatif.");
                return null;
            }
            return new AsetDigital(0, nama, stok, harga);
        } catch (NumberFormatException e) {
            showWarning("Salah input! Harga dan stok harus angka (tanpa titik ribuan, desimal boleh pakai koma).");
            return null;
        }
    }

    @FXML
    private void handleSubmit() {
        AsetDigital baru = bacaForm();
        if (baru == null) {
            return;
        }
        Penjual penjual = Sesi.getPenjualAktif();
        if (penjual.cariAset(baru.getNamaAset()) != null) {
            showWarning("Aset " + baru.getNamaAset() + " sudah ada. Pilih di tabel lalu klik Update.");
            return;
        }
        try {
            baru.setId(asetDAO.insert(baru, penjual.getId()));
            penjual.addKatalog(baru);
            showAlert("Berhasil", "Aset " + baru.getNamaAset() + " disimpan ke database.");
            clearForm();
        } catch (SQLException e) {
            showError("Gagal menyimpan", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleUpdate() {
        AsetDigital dipilih = tblAset.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau diubah.");
            return;
        }
        AsetDigital form = bacaForm();
        if (form == null) {
            return;
        }
        AsetDigital sama = Sesi.getPenjualAktif().cariAset(form.getNamaAset());
        if (sama != null && sama != dipilih) {
            showWarning("Nama aset " + form.getNamaAset() + " sudah dipakai aset lain.");
            return;
        }
        if (!konfirmasi("Yakin mau mengubah aset " + dipilih.getNamaAset() + "?")) {
            return;
        }
        form.setId(dipilih.getId());
        try {
            asetDAO.update(form);
            dipilih.setNamaAset(form.getNamaAset());
            dipilih.setHargaPerUnit(form.getHargaPerUnit());
            dipilih.setJumlahAset(form.getJumlahAset());
            tblAset.refresh();
            showAlert("Berhasil", "Aset berhasil diubah.");
            tblAset.getSelectionModel().clearSelection();
        } catch (SQLException e) {
            showError("Gagal mengubah", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDelete() {
        AsetDigital dipilih = tblAset.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau dihapus.");
            return;
        }
        if (!konfirmasi("Yakin mau menghapus aset " + dipilih.getNamaAset() + " dari katalog?")) {
            return;
        }
        try {
            asetDAO.delete(dipilih.getId());
            Sesi.getPenjualAktif().hapusKatalog(dipilih);
            tblAset.getSelectionModel().clearSelection();
        } catch (SQLException e) {
            showError("Gagal menghapus", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleMuatUlang() {
        muatData();
    }

    @FXML
    private void handleBersihkan() {
        tblAset.getSelectionModel().clearSelection();
        clearForm();
    }

    @Override
    protected void clearForm() {
        txtNama.clear();
        txtHarga.clear();
        txtStok.clear();
    }
}
