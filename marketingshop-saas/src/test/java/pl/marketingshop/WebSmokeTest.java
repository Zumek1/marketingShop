package pl.marketingshop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sprawdza, że każda rola widzi swoje ekrany (na danych demo) i nie ma dostępu do cudzych. */
@SpringBootTest(properties = {"app.demo-data=true", "spring.datasource.url=jdbc:h2:mem:web;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class WebSmokeTest {

    @Autowired MockMvc mvc;
    @Autowired UserDetailsService uds;

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/catalog")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void repScreens() throws Exception {
        var rep = user(uds.loadUserByUsername("pm1@pharma.demo"));
        mvc.perform(get("/catalog").with(rep)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Roll-up")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Lodówka"))));
        mvc.perform(get("/cart").with(rep)).andExpect(status().isOk());
        mvc.perform(get("/orders").with(rep)).andExpect(status().isOk());
        mvc.perform(get("/admin/products").with(rep)).andExpect(status().isForbidden());
        mvc.perform(get("/reports").with(rep)).andExpect(status().isForbidden());
    }

    @Test
    void managerAdminAndWarehouseScreens() throws Exception {
        var mgr = user(uds.loadUserByUsername("kierownik.polnoc@pharma.demo"));
        mvc.perform(get("/approvals").with(mgr)).andExpect(status().isOk());
        mvc.perform(get("/reports").with(mgr)).andExpect(status().isOk());

        var admin = user(uds.loadUserByUsername("admin@pharma.demo"));
        mvc.perform(get("/reports").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/reports/orders.csv").with(admin)).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("zamowienia")));
        mvc.perform(get("/admin/products").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/admin/users").with(admin)).andExpect(status().isOk());

        var wh = user(uds.loadUserByUsername("magazyn@pharma.demo"));
        mvc.perform(get("/warehouse").with(wh)).andExpect(status().isOk());
        mvc.perform(get("/approvals").with(wh)).andExpect(status().isForbidden());
    }
}
