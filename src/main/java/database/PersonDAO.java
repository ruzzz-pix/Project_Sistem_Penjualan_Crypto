package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import main.java.model.Customer;
import main.java.model.Pembayaran;
import main.java.model.Penjual;
import main.java.model.Person;

/*
 * DAO untuk Person dengan inheritance model Joined Table (materi TM12):
 * tabel person (parent), customer dan penjual (child, PK sekaligus FK ke person.id).
 * Rekening penjual disimpan lewat PembayaranDAO dalam transaksi yang sama.
 */
public class PersonDAO {
    private final PembayaranDAO pembayaranDAO = new PembayaranDAO();

    private static final String SELECT_SEMUA =
            "SELECT p.id, p.kode, p.nama, p.peran, "
            + "c.customer_id, c.alamat_wallet, "
            + "pj.penjual_id, pj.perusahaan, pj.username, pj.password, "
            + "r.id AS rekening_id, r.bank, r.nomor_rekening, r.atas_nama "
            + "FROM person p "
            + "LEFT JOIN customer c ON c.customer_id = p.id "
            + "LEFT JOIN penjual pj ON pj.penjual_id = p.id "
            + "LEFT JOIN pembayaran r ON r.id = pj.rekening_id ";

    // RETRIEVE semua pihak, objeknya dibuat sesuai tabel child yang terisi
    public List<Person> findAll() throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.semuaPihak();
        }
        List<Person> hasil = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(SELECT_SEMUA + "ORDER BY p.id")) {
            while (rs.next()) {
                Person p = toPerson(rs);
                if (p != null) {
                    hasil.add(p);
                }
            }
        }
        return hasil;
    }

    public List<Customer> findAllCustomer() throws SQLException {
        List<Customer> hasil = new ArrayList<>();
        for (Person p : findAll()) {
            if (p instanceof Customer) {
                hasil.add((Customer) p);
            }
        }
        return hasil;
    }

    // dipakai form login
    public Penjual findPenjualByUsername(String username) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.cariPenjual(username);
        }
        String sql = SELECT_SEMUA + "WHERE pj.username = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return (Penjual) toPerson(rs);
                }
            }
        }
        return null;
    }

    private Person toPerson(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String kode = rs.getString("kode");
        String nama = rs.getString("nama");
        if (rs.getObject("customer_id") != null) {
            return new Customer(id, kode, nama, rs.getString("alamat_wallet"));
        }
        if (rs.getObject("penjual_id") != null) {
            Pembayaran rekening = null;
            if (rs.getObject("rekening_id") != null) {
                rekening = new Pembayaran(rs.getInt("rekening_id"), rs.getString("bank"),
                        rs.getString("nomor_rekening"), rs.getString("atas_nama"));
            }
            Penjual pj = new Penjual(id, kode, nama, rs.getString("perusahaan"), rekening);
            pj.signUp(rs.getString("username"), rs.getString("password"));
            return pj;
        }
        return null; // Person abstract: baris tanpa child dilewati
    }

    // CREATE: insert ke person lalu ke tabel child. Mengembalikan id baru.
    public int insert(Person p) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.tambahPihak(p);
        }
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (p instanceof Penjual) {
                    Pembayaran rek = ((Penjual) p).getRekening();
                    rek.setId(pembayaranDAO.insert(conn, rek));
                }
                int id;
                String sql = "INSERT INTO person (kode, nama, peran) VALUES (?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(sql, new String[] { "id" })) {
                    pstmt.setString(1, p.getKode());
                    pstmt.setString(2, p.getNama());
                    pstmt.setString(3, p.getPeran());
                    pstmt.executeUpdate();
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mengambil id person baru");
                        }
                        id = keys.getInt(1);
                    }
                }
                insertChild(conn, id, p);
                conn.commit();
                return id;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private void insertChild(Connection conn, int id, Person p) throws SQLException {
        if (p instanceof Customer) {
            String sql = "INSERT INTO customer (customer_id, alamat_wallet) VALUES (?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, id);
                pstmt.setString(2, ((Customer) p).getAlamatWallet());
                pstmt.executeUpdate();
            }
        } else if (p instanceof Penjual) {
            Penjual pj = (Penjual) p;
            String sql = "INSERT INTO penjual (penjual_id, perusahaan, username, password, rekening_id) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, id);
                pstmt.setString(2, pj.getPerusahaan());
                pstmt.setString(3, pj.getUsername());
                pstmt.setString(4, pj.getPassword());
                pstmt.setInt(5, pj.getRekening().getId());
                pstmt.executeUpdate();
            }
        }
    }

    // UPDATE: person + child (+ rekening untuk penjual). Peran tidak bisa diganti.
    public void update(Person p) throws SQLException {
        if (DemoStore.AKTIF) {
            DemoStore.ubahPihak(p);
            return;
        }
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement pstmt = conn.prepareStatement("UPDATE person SET kode = ?, nama = ? WHERE id = ?")) {
                    pstmt.setString(1, p.getKode());
                    pstmt.setString(2, p.getNama());
                    pstmt.setInt(3, p.getId());
                    pstmt.executeUpdate();
                }
                if (p instanceof Customer) {
                    try (PreparedStatement pstmt = conn.prepareStatement("UPDATE customer SET alamat_wallet = ? WHERE customer_id = ?")) {
                        pstmt.setString(1, ((Customer) p).getAlamatWallet());
                        pstmt.setInt(2, p.getId());
                        pstmt.executeUpdate();
                    }
                } else if (p instanceof Penjual) {
                    Penjual pj = (Penjual) p;
                    // penjual yang belum punya rekening dibuatkan barisnya dulu
                    if (pj.getRekening().getId() == 0) {
                        pj.getRekening().setId(pembayaranDAO.insert(conn, pj.getRekening()));
                    } else {
                        pembayaranDAO.update(conn, pj.getRekening());
                    }
                    String sql = "UPDATE penjual SET perusahaan = ?, username = ?, password = ?, rekening_id = ? WHERE penjual_id = ?";
                    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                        pstmt.setString(1, pj.getPerusahaan());
                        pstmt.setString(2, pj.getUsername());
                        pstmt.setString(3, pj.getPassword());
                        pstmt.setInt(4, pj.getRekening().getId());
                        pstmt.setInt(5, pj.getId());
                        pstmt.executeUpdate();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // DELETE: baris child ikut terhapus (ON DELETE CASCADE), rekening penjual dihapus juga.
    // Gagal (SQLException) kalau pihak ini masih dipakai di transaksi.
    public void delete(Person p) throws SQLException {
        if (DemoStore.AKTIF) {
            DemoStore.hapusPihak(p);
            return;
        }
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM person WHERE id = ?")) {
                    pstmt.setInt(1, p.getId());
                    pstmt.executeUpdate();
                }
                if (p instanceof Penjual && ((Penjual) p).getRekening() != null) {
                    pembayaranDAO.delete(conn, ((Penjual) p).getRekening().getId());
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // kode otomatis, misalnya CST-003 atau PJ-002
    public String kodeBaru(String awalan) throws SQLException {
        if (DemoStore.AKTIF) {
            return DemoStore.kodeBaru(awalan);
        }
        int terbesar = 0;
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT kode FROM person WHERE kode LIKE ?")) {
            pstmt.setString(1, awalan + "-%");
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    try {
                        terbesar = Math.max(terbesar, Integer.parseInt(rs.getString("kode").substring(awalan.length() + 1)));
                    } catch (NumberFormatException e) {
                        // kode yang bukan angka dilewati
                    }
                }
            }
        }
        return String.format("%s-%03d", awalan, terbesar + 1);
    }
}
