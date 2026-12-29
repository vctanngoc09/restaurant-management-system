package vn.edu.ut.resto.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.ut.resto.model.Role;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.model.enums.ERole;
import vn.edu.ut.resto.repository.RoleRepository;
import vn.edu.ut.resto.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Configuration
@PropertySource(value = {"file:./.env", "file:./backend/.env"}, ignoreResourceNotFound = true, encoding = "UTF-8")
public class DataInitializer {

    @Bean
    public CommandLineRunner initData(RoleRepository roleRepository,
                                      UserRepository userRepository,
                                      PasswordEncoder passwordEncoder,
                                      @Value("${app.auth.bootstrap-username:}") String initialUsername,
                                      @Value("${app.auth.bootstrap-password:}") String initialPassword) {
        return args -> {

            // 1. Tự động quét và thêm tất cả các Role có trong Enum nếu chưa tồn tại
            for (ERole eRole : ERole.values()) {
                if (roleRepository.findByName(eRole).isEmpty()) {
                    Role role = new Role();
                    role.setName(eRole);
                    roleRepository.save(role);
                    System.out.println("Đã khởi tạo quyền vào CSDL: " + eRole.name());
                }
            }

            // Chỉ khởi tạo lần đầu. Thay đổi cấu hình không tạo thêm admin hoặc ghi đè tài khoản cũ.
            if (userRepository.count() != 0) return;

            String username = initialUsername.strip();
            if (username.isEmpty() || initialPassword.isBlank()) {
                System.err.println("Chưa tạo admin. Đặt ADMIN_INITIAL_USERNAME và ADMIN_INITIAL_PASSWORD trong backend/.env.");
                return;
            }
            if (username.length() > 20) {
                System.err.println("Chưa tạo admin. ADMIN_INITIAL_USERNAME tối đa 20 ký tự.");
                return;
            }
            if (initialPassword.length() < 8 || initialPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
                System.err.println("Chưa tạo admin. ADMIN_INITIAL_PASSWORD cần ít nhất 8 ký tự và tối đa 72 byte UTF-8.");
                return;
            }

            Role adminRole = roleRepository.findByName(ERole.ROLE_ADMIN)
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy quyền ADMIN"));
            User admin = new User(username, passwordEncoder.encode(initialPassword), "Quản lý nhà hàng", "0999999993");
            admin.setRoles(Set.of(adminRole));
            userRepository.save(admin);
            System.out.println("Đã khởi tạo tài khoản quản trị.");
        };
    }
}
