package prelovedbooks;

/**
 * Class User — class induk (abstract) untuk semua aktor aplikasi.
 *
 * Konsep OOP: ABSTRAKSI & ENKAPSULASI — getDetailProfile() dan
 * getRingkasanProfile() dideklarasikan abstract agar diimplementasikan
 * secara polimorfik oleh Mahasiswa dan Admin.
 */
public abstract class User {

    protected String username;
    protected String name;
    protected String phoneNumber;
    protected String email;
    protected String statusAkun; // "aktif" atau "nonaktif"

    public User(String username, String name, String phoneNumber, String email) {
        this(username, name, phoneNumber, email, "aktif");
    }

    public User(String username, String name, String phoneNumber, String email, String statusAkun) {
        this.username = username;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.statusAkun = (statusAkun == null || statusAkun.trim().isEmpty())
                ? "aktif" : statusAkun.trim().toLowerCase();
    }

    /** Method abstract — wajib dioverride tiap class turunan. */
    public abstract void getDetailProfile();

    /** Versi string ringkas untuk panel profil pada GUI Swing. */
    public abstract String getRingkasanProfile();

    public String getUsername() { return username; }
    public String getName() { return name; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getEmail() { return email; }
    public String getStatusAkun() { return statusAkun; }
    public boolean isAktif() { return "aktif".equalsIgnoreCase(statusAkun); }
}
