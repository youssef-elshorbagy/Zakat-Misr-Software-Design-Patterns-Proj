package users;

import beneficiary.BeneficiaryService;
import core.DatabaseManager;
import volunteer.VolunteerService;

import java.util.ArrayList;
import java.util.List;

/** CRUD + authentication for all users (kept in memory, saved to the database by DataStore). */
public class UserService {

    private final DatabaseManager db = DatabaseManager.getInstance();
    private final List<User> users = new ArrayList<>();
    private final VolunteerService volunteerService;
    private final BeneficiaryService beneficiaryService;
    private int idCounter = 1;

    public UserService(VolunteerService volunteerService, BeneficiaryService beneficiaryService) {
        this.volunteerService = volunteerService;
        this.beneficiaryService = beneficiaryService;
    }

    // ---- Create ----
    public User createAccount(Registration r) {
        if (r == null || r.role == null) throw new IllegalArgumentException("Role is required");
        if (r.fullName == null || r.fullName.isBlank()) throw new IllegalArgumentException("Full name is required");
        if (r.email == null || !r.email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Enter a valid e-mail address");
        validatePhone(r.phone);
        if (r.password == null || r.password.length() < 6)
            throw new IllegalArgumentException("Password must be at least 6 characters");
        if (findByEmail(r.email) != null) throw new IllegalArgumentException("E-mail is already registered");

        int id = idCounter++;
        User u;
        switch (r.role) {
            case "Donor":
                u = new Donor(id, r.fullName.trim(), r.email.trim(), r.phone.trim(), r.password,
                        r.address == null ? "" : r.address.trim(),
                        r.preferredChannel == null ? "email" : r.preferredChannel);
                break;
            case "Volunteer":
                Volunteer v = new Volunteer(id, r.fullName.trim(), r.email.trim(), r.phone.trim(), r.password);
                volunteerService.registerVolunteer(v);
                u = v;
                break;
            case "Beneficiary":
                if (r.nationalId == null || !r.nationalId.matches("\\d{14}"))
                    throw new IllegalArgumentException("National ID must be 14 digits");
                if (r.familySize <= 0) throw new IllegalArgumentException("Family size must be at least 1");
                if (r.monthlyIncome < 0) throw new IllegalArgumentException("Income cannot be negative");
                Beneficiary b = new Beneficiary(id, r.fullName.trim(), r.email.trim(), r.phone.trim(), r.password,
                        r.nationalId, r.familySize, r.monthlyIncome);
                beneficiaryService.registerBeneficiary(b);
                u = b;
                break;
            case "Admin":
                u = new Admin(id, r.fullName.trim(), r.email.trim(), r.phone.trim(), r.password, Math.max(1, r.roleLevel));
                break;
            default:
                throw new IllegalArgumentException("Unknown role: " + r.role);
        }
        users.add(u);
        db.executeUpdate("INSERT INTO users (id, role, name, email) VALUES (" + id + ", '" + r.role + "', '"
                + u.getFullName() + "', '" + u.getEmail() + "')");
        return u;
    }


    public void restore(User u, boolean deleted) {
        idCounter = Math.max(idCounter, u.getUserId() + 1);
        if (deleted) return;
        users.add(u);
        if (u instanceof Volunteer) volunteerService.registerVolunteer((Volunteer) u);
        if (u instanceof Beneficiary) beneficiaryService.registerBeneficiary((Beneficiary) u);
    }

    /** Used for seeding demo data (accounts that already exist). */
    public int nextId() { return idCounter++; }

    // ---- Read ----
    public User authenticate(String email, String password) {
        if (email == null || password == null) return null;
        for (User u : users) if (u.login(email.trim(), password)) return u;
        return null;
    }

    public User findByEmail(String email) {
        if (email == null) return null;
        for (User u : users) if (u.getEmail().equalsIgnoreCase(email.trim())) return u;
        return null;
    }

    public List<User> getAll() { return new ArrayList<>(users); }

    /** Diagram name for getAll(). */
    public List<User> findAll() { return getAll(); }

    public User findById(int userId) {
        for (User u : users) if (u.getUserId() == userId) return u;
        throw new IllegalArgumentException("User #" + userId + " not found");
    }

    public int countAdmins() {
        int n = 0;
        for (User u : users) if (u instanceof Admin) n++;
        return n;
    }

    // ---- Update ----
    public void update(User u) {
        if (!users.contains(u)) throw new IllegalArgumentException("User not found");
        db.executeUpdate("UPDATE users SET name='" + u.getFullName() + "', phone='" + u.getPhone()
                + "' WHERE id=" + u.getUserId());
    }

    public void activate(int userId) {
        findById(userId).activate();
        db.executeUpdate("UPDATE users SET active=true WHERE id=" + userId);
    }

    public void deactivate(int userId) {
        User u = findById(userId);
        if (u instanceof Admin && u.isActive() && countActiveAdmins() <= 1)
            throw new IllegalStateException("Cannot deactivate the last active admin");
        u.deactivate();
        db.executeUpdate("UPDATE users SET active=false WHERE id=" + userId);
    }

    /**
     * Changes a user's role between Donor, Volunteer and Admin (same id, e-mail and password).
     * Beneficiary is excluded: it needs national id / income data that other roles do not have.
     * @return the new user object that replaces the old one
     */
    public User changeRole(int userId, String role) {
        User old = findById(userId);
        if (old.getRole().equals(role)) return old;
        if ("Beneficiary".equals(role) || old instanceof Beneficiary)
            throw new IllegalArgumentException("Beneficiary accounts cannot be converted - register a new account instead");
        if (old instanceof Admin && countActiveAdmins() <= 1)
            throw new IllegalStateException("Cannot change the role of the last admin");
        User u;
        switch (role) {
            case "Donor": u = new Donor(old); break;
            case "Volunteer": u = new Volunteer(old); break;
            case "Admin": u = new Admin(old, 1); break;
            default: throw new IllegalArgumentException("Unknown role: " + role);
        }
        if (old instanceof Volunteer) volunteerService.removeVolunteer((Volunteer) old);
        if (u instanceof Volunteer) volunteerService.registerVolunteer((Volunteer) u);
        users.set(users.indexOf(old), u);
        db.executeUpdate("UPDATE users SET role='" + role + "' WHERE id=" + userId);
        return u;
    }

    private int countActiveAdmins() {
        int n = 0;
        for (User u : users) if (u instanceof Admin && u.isActive()) n++;
        return n;
    }

    // ---- Delete ----
    public void delete(User u) {
        if (!users.remove(u)) throw new IllegalArgumentException("User not found");
        if (u instanceof Volunteer) volunteerService.removeVolunteer((Volunteer) u);
        if (u instanceof Beneficiary) beneficiaryService.removeBeneficiary((Beneficiary) u);
        db.executeUpdate("DELETE FROM users WHERE id=" + u.getUserId());
    }

    public static void validatePhone(String phone) {
        if (phone == null || !phone.trim().matches("\\+?\\d{8,15}"))
            throw new IllegalArgumentException("Phone must be 8-15 digits");
    }
}