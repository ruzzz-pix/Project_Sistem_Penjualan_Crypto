package main.java.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/*
 * Class Pembayaran
 * Rekening tujuan transfer milik penjual.
 */
public class Pembayaran {
    // variables - private
    private int id;
    private final StringProperty bank = new SimpleStringProperty();
    private final StringProperty nomorRekening = new SimpleStringProperty();
    private final StringProperty atasNama = new SimpleStringProperty();

    // constructor - public
    public Pembayaran(int id, String bank, String nomorRekening, String atasNama) {
        setId(id);
        setBank(bank);
        setNomorRekening(nomorRekening);
        setAtasNama(atasNama);
    }

    public Pembayaran() {
        this(0, "", "", "");
    }

    // setters and getters - public
    public void setId(int id) {
        this.id = id;
    }

    public void setBank(String bank) {
        this.bank.set(bank);
    }

    public void setNomorRekening(String nomorRekening) {
        this.nomorRekening.set(nomorRekening);
    }

    public void setAtasNama(String atasNama) {
        this.atasNama.set(atasNama);
    }

    public int getId() {
        return id;
    }

    public String getBank() {
        return bank.get();
    }

    public String getNomorRekening() {
        return nomorRekening.get();
    }

    public String getAtasNama() {
        return atasNama.get();
    }

    public StringProperty bankProperty() {
        return bank;
    }

    public StringProperty nomorRekeningProperty() {
        return nomorRekening;
    }

    public StringProperty atasNamaProperty() {
        return atasNama;
    }

    @Override
    public String toString() {
        return getBank() + " " + getNomorRekening() + " a.n. " + getAtasNama();
    }
}
