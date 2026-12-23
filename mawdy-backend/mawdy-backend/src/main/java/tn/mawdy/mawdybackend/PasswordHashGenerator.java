package tn.mawdy.mawdybackend;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashGenerator {
    public static void main(String[] args) {
        String password = args.length > 0 ? args[0] : System.getenv("MAWDY_SEED_PASSWORD");
        if (password == null || password.isBlank()) {
            System.err.println("Usage: pass password as argument or set MAWDY_SEED_PASSWORD environment variable.");
            System.exit(1);
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode(password);

        System.out.println("Hash BCrypt : " + hash);
    }
}
