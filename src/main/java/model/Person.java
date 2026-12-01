package main.java.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/*
 * Class Person (abstract)
 * Induk dari Customer dan Penjual, jadi nggak bisa dibuat objeknya langsung.
 * id ditambahin buat primary key waktu nanti pakai database.
 */
public abstract class Person {
    // variables - private
    private int id;
    private final StringProperty kode = new SimpleStringProperty();
    private final StringProperty nama = new SimpleStringProperty();

    // constructor - public
    public Person(int id, String kode, String nama) {
        setId(id);
        setKode(kode);
        setNama(nama);
    }

    public Person() {
        this(0, "", "");
    }

    // setters and getters - public
    public void setId(int id) {
        this.id = id;
    }

    public void setKode(String kode) {
        this.kode.set(kode);
    }

    public void setNama(String nama) {
        this.nama.set(nama);
    }

    public int getId() {
        return id;
    }

    public String getKode() {
        return kode.get();
    }

    public String getNama() {
        return nama.get();
    }

    // property dipakai TableView biar tabel ikut update
    public StringProperty kodeProperty() {
        return kode;
    }

    public StringProperty namaProperty() {
        return nama;
    }

    // abstract method, wajib diisi Customer dan Penjual
    public abstract String getPeran();

    public abstract boolean validate();

    @Override
    public String toString() {
        return getKode() + " - " + getNama();
    }
}
