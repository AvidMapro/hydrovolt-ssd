package ec.edu.uce.hydrovolt;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class SeedPasswordHashTest {

    private static final Path SEED_SQL = Path.of("src/main/resources/db/migration/V2__seed_data.sql");

    @Test
    void seedHashesMatchInitialCredentials() throws IOException {
        String sql = Files.readString(SEED_SQL, StandardCharsets.UTF_8);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String adminHash = extractHashForUsername(sql, "admin");
        String jefeHash = extractHashForUsername(sql, "jefe.planta");

        assertThat(encoder.matches("Admin2026!", adminHash)).isTrue();
        assertThat(encoder.matches("Planta2026!", jefeHash)).isTrue();
    }

    private String extractHashForUsername(String sql, String username) {
        Pattern pattern = Pattern.compile(
                "'" + Pattern.quote(username) + "'\\s*,\\s*'(\\$2[aby]\\$\\d{2}\\$[^']+)'",
                Pattern.MULTILINE
        );
        Matcher matcher = pattern.matcher(sql);
        assertThat(matcher.find())
                .withFailMessage("No se encontró hash BCrypt en V2__seed_data.sql para usuario: %s", username)
                .isTrue();
        return matcher.group(1);
    }
}
