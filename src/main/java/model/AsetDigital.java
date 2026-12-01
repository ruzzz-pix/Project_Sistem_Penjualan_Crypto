package main.java.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/*
 * Class AsetDigital
 * Aset crypto yang dijual. Di katalog jumlahAset berarti stok,
 * di pesanan berarti jumlah yang dibeli.
 * alamatWallet dan hashKirim hanya terisi kalau aset ini jadi item pesanan:
 * BTC dan ETH beda jaringan, jadi tiap aset punya wallet tujuan dan hash pengiriman sendiri.
 */
public class AsetDigital {
    // variables - private
    private int id;
    private final StringProperty namaAset = new SimpleStringProperty();
    private final DoubleProperty jumlahAset = new SimpleDoubleProperty();
    private final DoubleProperty hargaPerUnit = new SimpleDoubleProperty();
    private final StringProperty alamatWallet = new SimpleStringProperty("-");
    private final StringProperty hashKirim = new SimpleStringProperty("-");

    // constructor - public
    public AsetDigital(int id, String namaAset, double jumlahAset, double hargaPerUnit) {
        setId(id);
        setNamaAset(namaAset);
        setJumlahAset(jumlahAset);
        setHargaPerUnit(hargaPerUnit);
    }

    public AsetDigital() {
        this(0, "", 0, 0);
    }

    // setters and getters - public
    public void setId(int id) {
        this.id = id;
    }

    public void setNamaAset(String namaAset) {
        this.namaAset.set(namaAset);
    }

    public void setJumlahAset(double jumlahAset) {
        this.jumlahAset.set(jumlahAset);
    }

    public void setHargaPerUnit(double hargaPerUnit) {
        this.hargaPerUnit.set(hargaPerUnit);
    }

    public int getId() {
        return id;
    }

    public String getNamaAset() {
        return namaAset.get();
    }

    public double getJumlahAset() {
        return jumlahAset.get();
    }

    public double getHargaPerUnit() {
        return hargaPerUnit.get();
    }

    public StringProperty namaAsetProperty() {
        return namaAset;
    }

    public DoubleProperty jumlahAsetProperty() {
        return jumlahAset;
    }

    public DoubleProperty hargaPerUnitProperty() {
        return hargaPerUnit;
    }

    public void setAlamatWallet(String alamatWallet) {
        this.alamatWallet.set(alamatWallet);
    }

    public void setHashKirim(String hashKirim) {
        this.hashKirim.set(hashKirim);
    }

    public String getAlamatWallet() {
        return alamatWallet.get();
    }

    public String getHashKirim() {
        return hashKirim.get();
    }

    public StringProperty alamatWalletProperty() {
        return alamatWallet;
    }

    public StringProperty hashKirimProperty() {
        return hashKirim;
    }

    public double hitungNilaiAset() {
        return getJumlahAset() * getHargaPerUnit();
    }

    @Override
    public String toString() {
        return getNamaAset();
    }
}
