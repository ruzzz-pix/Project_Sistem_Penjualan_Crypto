package main.java.controller;

import java.sql.SQLException;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import main.java.database.DemoStore;
import main.java.database.PersonDAO;
import main.java.model.Customer;
import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.Person;

/*
 * Controller tab Manage People (person_table.fxml).
 * Customer dan Penjual ada di satu tabel bertipe Person (polymorphism).
 * Rekening (class Pembayaran) diisi bersama data penjual.
 */
public class PersonTableController extends BaseController {
    @FXML private TextField txtKode;
    @FXML private TextField txtNama;
    @FXML private ComboBox<String> cbPeran;

    // field khusus Customer
    @FXML private GridPane boxCustomer;
    @FXML private TextField txtWallet;

    // field khusus Penjual
    @FXML private GridPane boxPenjual;
    @FXML private TextField txtPerusahaan;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private TextField txtBank;
    @FXML private TextField txtNomorRekening;
    @FXML private TextField txtAtasNama;

    @FXML private TableView<Person> tblPihak;
    @FXML private TableColumn<Person, String> colPeran;
    @FXML private TableColumn<Person, String> colLainnya;
    @FXML private Label lblStatus;

    private final ObservableList<Person> data = FXCollections.observableArrayList();
    private final PersonDAO personDAO = new PersonDAO();

    @FXML
    public void initialize() {
        cbPeran.valueProperty().addListener((obs, lama, baru) -> aturFormPeran(baru));
        aturFormPeran(cbPeran.getValue());

        // kolom Peran dan Lainnya diisi lewat method milik child class
        colPeran.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPeran()));
        colLainnya.setCellValueFactory(cell -> new ReadOnlyStringWrapper(infoLainnya(cell.getValue())));
        tblPihak.setItems(data);

        tblPihak.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                isiForm(baru);
            } else {
                clearForm();
            }
        });
        muatData();
    }

    private void muatData() {
        try {
            data.setAll(personDAO.findAll());
            lblStatus.setText(DemoStore.statusTerhubung() + " (" + data.size() + " pihak)");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    // polymorphism: cek tipe asli objek, lalu cast untuk ambil atribut khususnya
    private String infoLainnya(Person p) {
        if (p instanceof Customer) {
            return "Wallet: " + ((Customer) p).getAlamatWallet();
        } else if (p instanceof Penjual) {
            Penjual pj = (Penjual) p;
            return pj.getPerusahaan() + " | Username: " + pj.getUsername()
                    + (pj.getRekening() != null ? " | " + pj.getRekening() : "");
        }
        return "-";
    }

    private void aturFormPeran(String peran) {
        boolean customer = "Customer".equals(peran);
        boxCustomer.setVisible(customer);
        boxCustomer.setManaged(customer);
        boxPenjual.setVisible(!customer);
        boxPenjual.setManaged(!customer);
    }

    private void isiForm(Person p) {
        clearForm();
        txtKode.setText(p.getKode());
        txtNama.setText(p.getNama());
        cbPeran.setValue(p.getPeran());
        if (p instanceof Customer) {
            txtWallet.setText(((Customer) p).getAlamatWallet());
        } else if (p instanceof Penjual) {
            Penjual pj = (Penjual) p;
            txtPerusahaan.setText(pj.getPerusahaan());
            txtUsername.setText(pj.getUsername());
            txtPassword.setText(pj.getPassword());
            if (pj.getRekening() != null) {
                txtBank.setText(pj.getRekening().getBank());
                txtNomorRekening.setText(pj.getRekening().getNomorRekening());
                txtAtasNama.setText(pj.getRekening().getAtasNama());
            }
        }
    }

    private String teks(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    // bikin objek dari isi form, null kalau data rekening belum benar
    private Person bacaForm(int id) {
        if ("Customer".equals(cbPeran.getValue())) {
            return new Customer(id, teks(txtKode), teks(txtNama), teks(txtWallet));
        }
        if (teks(txtBank).isEmpty() || teks(txtAtasNama).isEmpty() || !teks(txtNomorRekening).matches("\\d{6,20}")) {
            showWarning("Data rekening belum benar.\nBank dan atas nama wajib diisi, nomor rekening angka saja (6 sampai 20 digit).");
            return null;
        }
        Pembayaran rekening = new Pembayaran(0, teks(txtBank), teks(txtNomorRekening), teks(txtAtasNama));
        Penjual pj = new Penjual(id, teks(txtKode), teks(txtNama), teks(txtPerusahaan), rekening);
        pj.signUp(teks(txtUsername), txtPassword.getText());
        return pj;
    }

    private String pesanTidakValid(Person p) {
        if (p instanceof Customer) {
            return "Data customer belum valid.\nNama dan alamat wallet wajib diisi.";
        }
        return "Data penjual belum valid.\nNama wajib diisi, username minimal 4 karakter tanpa spasi, "
                + "dan password minimal 6 karakter.";
    }

    private boolean kodeSudahDipakai(String kode, Person kecuali) {
        for (Person p : data) {
            if (p != kecuali && p.getKode().equalsIgnoreCase(kode)) {
                return true;
            }
        }
        return false;
    }

    private boolean usernameSudahDipakai(Person baru, Person kecuali) {
        if (!(baru instanceof Penjual)) {
            return false;
        }
        String username = ((Penjual) baru).getUsername();
        for (Person p : data) {
            if (p != kecuali && p instanceof Penjual && username.equalsIgnoreCase(((Penjual) p).getUsername())) {
                return true;
            }
        }
        return false;
    }

    @FXML
    private void handleSubmit() {
        Person baru = bacaForm(0);
        if (baru == null) {
            return;
        }
        if (!baru.validate()) {
            showWarning(pesanTidakValid(baru));
            return;
        }
        if (!baru.getKode().isEmpty() && kodeSudahDipakai(baru.getKode(), null)) {
            showWarning("Kode " + baru.getKode() + " sudah dipakai.");
            return;
        }
        if (usernameSudahDipakai(baru, null)) {
            showWarning("Username sudah dipakai penjual lain.");
            return;
        }
        try {
            if (baru.getKode().isEmpty()) {
                baru.setKode(personDAO.kodeBaru(baru instanceof Customer ? "CST" : "PJ"));
            }
            baru.setId(personDAO.insert(baru));
            data.add(baru);
            showAlert("Berhasil", baru.getPeran() + " " + baru.getNama() + " disimpan ke database.");
            clearForm();
        } catch (SQLException e) {
            showError("Gagal menyimpan", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleUpdate() {
        Person dipilih = tblPihak.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau diubah.");
            return;
        }
        if (!dipilih.getPeran().equals(cbPeran.getValue())) {
            showWarning("Peran tidak bisa diubah. Hapus datanya lalu tambahkan lagi dengan peran baru.");
            return;
        }
        Person form = bacaForm(dipilih.getId());
        if (form == null) {
            return;
        }
        if (form.getKode().isEmpty()) {
            form.setKode(dipilih.getKode());
        }
        if (!form.validate()) {
            showWarning(pesanTidakValid(form));
            return;
        }
        if (kodeSudahDipakai(form.getKode(), dipilih) || usernameSudahDipakai(form, dipilih)) {
            showWarning("Kode atau username sudah dipakai data lain.");
            return;
        }
        if (!konfirmasi("Yakin mau mengubah data " + dipilih.getNama() + "?")) {
            return;
        }
        // rekening lama tetap dipakai (id-nya sama), isinya yang diganti
        if (form instanceof Penjual && ((Penjual) dipilih).getRekening() != null) {
            ((Penjual) form).getRekening().setId(((Penjual) dipilih).getRekening().getId());
        }
        try {
            personDAO.update(form);
            data.set(data.indexOf(dipilih), form);
            if (Sesi.getPenjualAktif() != null && form.getId() == Sesi.getPenjualAktif().getId()) {
                Penjual aktif = Sesi.getPenjualAktif();
                Penjual f = (Penjual) form;
                aktif.setNama(f.getNama());
                aktif.setPerusahaan(f.getPerusahaan());
                aktif.setRekening(f.getRekening());
                aktif.signUp(f.getUsername(), f.getPassword());
            }
            showAlert("Berhasil", "Data berhasil diubah.");
            tblPihak.getSelectionModel().clearSelection();
        } catch (SQLException e) {
            showError("Gagal mengubah", e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleDelete() {
        Person dipilih = tblPihak.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau dihapus.");
            return;
        }
        if (Sesi.getPenjualAktif() != null && dipilih.getId() == Sesi.getPenjualAktif().getId()) {
            showWarning("Akun yang sedang login tidak bisa dihapus.");
            return;
        }
        if (!konfirmasi("Yakin mau menghapus " + dipilih.getNama() + "?")) {
            return;
        }
        try {
            personDAO.delete(dipilih);
            data.remove(dipilih);
            tblPihak.getSelectionModel().clearSelection();
        } catch (SQLException e) {
            // 23503 = foreign key: masih dipakai di tabel penjualan_crypto
            if ("23503".equals(e.getSQLState())) {
                showWarning(dipilih.getNama() + " masih punya transaksi, jadi tidak bisa dihapus.");
            } else {
                showError("Gagal menghapus", e.getMessage());
            }
            e.printStackTrace();
        }
    }

    @FXML
    private void handleBersihkan() {
        tblPihak.getSelectionModel().clearSelection();
        clearForm();
    }

    @Override
    protected void clearForm() {
        txtKode.clear();
        txtNama.clear();
        txtWallet.clear();
        txtPerusahaan.clear();
        txtUsername.clear();
        txtPassword.clear();
        txtBank.clear();
        txtNomorRekening.clear();
        txtAtasNama.clear();
    }
}
