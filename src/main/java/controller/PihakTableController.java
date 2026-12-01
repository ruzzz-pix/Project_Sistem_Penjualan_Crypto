package main.java.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import main.java.database.DataStore;
import main.java.model.Customer;
import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.PenjualanCrypto;
import main.java.model.Person;

/*
 * Controller tab Kelola Pihak (pihak_table.fxml).
 * Customer dan Penjual ada di satu tabel bertipe Person (polymorphism).
 * Field form berubah sesuai peran yang dipilih.
 */
public class PihakTableController extends BaseController {
    @FXML private TextField txtKode;
    @FXML private TextField txtNama;
    @FXML private ComboBox<String> cbPeran;

    @FXML private GridPane boxCustomer;
    @FXML private TextField txtWallet;

    @FXML private GridPane boxPenjual;
    @FXML private TextField txtPerusahaan;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private ComboBox<Pembayaran> cbRekening;

    @FXML private TableView<Person> tblPihak;
    @FXML private TableColumn<Person, String> colPeran;
    @FXML private TableColumn<Person, String> colLainnya;
    @FXML private Label lblStatus;

    @FXML
    public void initialize() {
        cbRekening.setItems(DataStore.getDaftarRekening());
        cbPeran.valueProperty().addListener((obs, lama, baru) -> aturFormPeran(baru));
        aturFormPeran(cbPeran.getValue());

        // kolom Peran dan Lainnya diisi lewat method yang di-override tiap child class
        colPeran.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPeran()));
        colLainnya.setCellValueFactory(cell -> new ReadOnlyStringWrapper(infoLainnya(cell.getValue())));

        tblPihak.setItems(DataStore.getDaftarPihak());
        tblPihak.getSelectionModel().selectedItemProperty().addListener((obs, lama, baru) -> {
            if (baru != null) {
                isiForm(baru);
            } else {
                clearForm();
            }
        });
        perbaruiStatus();
    }

    // polymorphism: cek tipe asli objek, lalu cast untuk ambil atribut khususnya
    private String infoLainnya(Person p) {
        if (p instanceof Customer) {
            return "Wallet: " + ((Customer) p).getAlamatWallet();
        } else if (p instanceof Penjual) {
            Penjual pj = (Penjual) p;
            return pj.getPerusahaan() + " | Username: " + pj.getUsername();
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
            cbRekening.setValue(pj.getRekening());
        }
    }

    // bikin objek dari isi form (id belum diisi)
    private Person bacaForm() {
        String kode = txtKode.getText() == null ? "" : txtKode.getText().trim();
        String nama = txtNama.getText() == null ? "" : txtNama.getText().trim();
        if ("Customer".equals(cbPeran.getValue())) {
            return new Customer(0, kode, nama, txtWallet.getText() == null ? "" : txtWallet.getText().trim());
        }
        Penjual pj = new Penjual(0, kode, nama, txtPerusahaan.getText(), cbRekening.getValue());
        pj.signUp(txtUsername.getText() == null ? "" : txtUsername.getText().trim(), txtPassword.getText());
        return pj;
    }

    private String pesanTidakValid(Person p) {
        if (p instanceof Customer) {
            return "Data customer belum valid.\nNama wajib diisi dan alamat wallet diawali 0x "
                    + "lalu minimal 6 karakter heksadesimal (contoh: 0xAbC123).";
        }
        return "Data penjual belum valid.\nNama wajib diisi, username minimal 4 karakter tanpa spasi, "
                + "password minimal 6 karakter, dan rekening wajib dipilih.";
    }

    private boolean kodeSudahDipakai(String kode, Person kecuali) {
        for (Person p : DataStore.getDaftarPihak()) {
            if (p != kecuali && p.getKode().equalsIgnoreCase(kode)) {
                return true;
            }
        }
        return false;
    }

    @FXML
    private void handleSubmit() {
        Person baru = bacaForm();
        if (!baru.validate()) {
            showWarning(pesanTidakValid(baru));
            return;
        }
        if (baru.getKode().isEmpty()) {
            baru.setKode(baru instanceof Customer ? DataStore.kodeCustomerBaru() : DataStore.kodePenjualBaru());
        } else if (kodeSudahDipakai(baru.getKode(), null)) {
            showWarning("Kode " + baru.getKode() + " sudah dipakai.");
            return;
        }
        baru.setId(DataStore.idPersonBaru());
        DataStore.getDaftarPihak().add(baru);
        showAlert("Berhasil", baru.getPeran() + " " + baru.getNama() + " ditambahkan.");
        clearForm();
        perbaruiStatus();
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
        Person form = bacaForm();
        if (!form.validate()) {
            showWarning(pesanTidakValid(form));
            return;
        }
        if (!form.getKode().isEmpty() && kodeSudahDipakai(form.getKode(), dipilih)) {
            showWarning("Kode " + form.getKode() + " sudah dipakai.");
            return;
        }
        if (!konfirmasi("Yakin mau mengubah data " + dipilih.getNama() + "?")) {
            return;
        }
        if (!form.getKode().isEmpty()) {
            dipilih.setKode(form.getKode());
        }
        dipilih.setNama(form.getNama());
        if (dipilih instanceof Customer) {
            ((Customer) dipilih).setAlamatWallet(((Customer) form).getAlamatWallet());
        } else {
            Penjual pj = (Penjual) dipilih;
            Penjual f = (Penjual) form;
            pj.setPerusahaan(f.getPerusahaan());
            pj.signUp(f.getUsername(), f.getPassword());
            pj.setRekening(f.getRekening());
        }
        tblPihak.refresh();
        showAlert("Berhasil", "Data berhasil diubah.");
        tblPihak.getSelectionModel().clearSelection();
    }

    @FXML
    private void handleDelete() {
        Person dipilih = tblPihak.getSelectionModel().getSelectedItem();
        if (dipilih == null) {
            showWarning("Pilih dulu baris di tabel yang mau dihapus.");
            return;
        }
        if (dipilih == DataStore.getPenjualAktif()) {
            showWarning("Penjual ini sedang dipakai sebagai admin aplikasi, jadi tidak bisa dihapus.");
            return;
        }
        for (PenjualanCrypto t : DataStore.getDaftarTransaksi()) {
            if (t.getCustomer() == dipilih || t.getPenjual() == dipilih) {
                showWarning(dipilih.getNama() + " masih punya transaksi (" + t.getInvoiceNo() + "), jadi tidak bisa dihapus.");
                return;
            }
        }
        if (konfirmasi("Yakin mau menghapus " + dipilih.getNama() + "?")) {
            DataStore.getDaftarPihak().remove(dipilih);
            tblPihak.getSelectionModel().clearSelection();
            perbaruiStatus();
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
        cbRekening.setValue(null);
    }

    private void perbaruiStatus() {
        int customer = 0;
        int penjual = 0;
        for (Person p : DataStore.getDaftarPihak()) {
            if (p instanceof Customer) {
                customer++;
            } else if (p instanceof Penjual) {
                penjual++;
            }
        }
        lblStatus.setText("Data sementara di memori (belum database) | " + penjual + " penjual, " + customer + " customer");
    }
}
