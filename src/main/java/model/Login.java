package main.java.model;

/*
 * Interface Login
 * Dipakai class yang punya akun (cuma Penjual/admin).
 * Form login baru dipakai setelah database siap.
 */
public interface Login {
    void signUp(String username, String password);  // otomatis public abstract

    boolean signIn(String username, String password);  // otomatis public abstract
}
