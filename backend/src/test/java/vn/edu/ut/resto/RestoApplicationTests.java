package vn.edu.ut.resto;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import vn.payos.PayOS;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RestoApplicationTests {
    @MockBean PayOS payOS;

    @Test
    void contextLoads() {
    }
}
