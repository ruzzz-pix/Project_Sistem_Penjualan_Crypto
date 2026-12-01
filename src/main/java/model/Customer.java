package main.java.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;


public class Customer extends Person {
    // variables - private
    private final StringProperty alamatWallet = new SimpleStringProperty();

    // constructor - public
    public Customer(int id, String kode, String nama, String alamatWallet) {
        super(id, kode, nama);
        setAlamatWallet(alamatWallet);
    }

    public Customer() {
        super();
        setAlamatWallet("");
    }

    // setters and getters - public
    public void setAlamatWallet(String alamatWallet) {
        this.alamatWallet.set(alamatWallet);
    }

    public String getAlamatWallet() {
        return alamatWallet.get();
    }

    public StringProperty alamatWalletProperty() {
        return alamatWallet;
    }

    // isi abstract method dari Person
    @Override
    public String getPeran() {
        return "Customer";
    }

    // nama dan wallet cukup tidak kosong. Format wallet tidak dicek karena ini demo.
    @Override
    public boolean validate() {
        return getNama() != null && !getNama().trim().isEmpty()
                && getAlamatWallet() != null && !getAlamatWallet().trim().isEmpty();
    }
}
