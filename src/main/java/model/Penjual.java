package main.java.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/*
 * Class Penjual
 * Penjual (admin), extends Person dan implements Login.
 * Rekeningnya dikasih lihat ke customer buat transfer.
 * Katalog isinya aset yang dijual (harga per unit dan stok).
 */
public class Penjual extends Person implements Login {
    // variables - private
    private final StringProperty perusahaan = new SimpleStringProperty();
    private String username;
    private String password;
    /** Association **/
    private Pembayaran rekening;
    private ObservableList<AsetDigital> katalog;
    /****************/

    // constructor - public
    public Penjual(int id, String kode, String nama, String perusahaan, Pembayaran rekening) {
        super(id, kode, nama);
        setPerusahaan(perusahaan);
        this.rekening = rekening;
        katalog = FXCollections.observableArrayList();
    }

    public Penjual() {
        super();
        setPerusahaan("");
        katalog = FXCollections.observableArrayList();
    }

    // setters and getters - public
    public void setPerusahaan(String perusahaan) {
        this.perusahaan.set(perusahaan);
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setRekening(Pembayaran rekening) {
        this.rekening = rekening;
    }

    public void addKatalog(AsetDigital aset) {
        katalog.add(aset);
    }

    public void hapusKatalog(AsetDigital aset) {
        katalog.remove(aset);
    }

    public String getPerusahaan() {
        return perusahaan.get();
    }

    public StringProperty perusahaanProperty() {
        return perusahaan;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public Pembayaran getRekening() {
        return rekening;
    }

    public ObservableList<AsetDigital> getKatalog() {
        return katalog;
    }

    // cari aset di katalog pakai nama, null kalau nggak ketemu
    public AsetDigital cariAset(String namaAset) {
        for (AsetDigital aset : katalog) {
            if (aset.getNamaAset().equalsIgnoreCase(namaAset)) {
                return aset;
            }
        }
        return null;
    }

    // isi abstract method dari Person
    @Override
    public String getPeran() {
        return "Penjual";
    }

    // username minimal 4 karakter tanpa spasi, password minimal 6 karakter, rekening wajib ada
    @Override
    public boolean validate() {
        return getNama() != null && !getNama().trim().isEmpty()
                && username != null && username.matches("\\S{4,}")
                && password != null && password.length() >= 6
                && rekening != null;
    }

    // dari interface Login
    @Override
    public void signUp(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public boolean signIn(String username, String password) {
        return this.username != null && this.username.equals(username)
                && this.password != null && this.password.equals(password);
    }
}
