package com.kinoapp.kino;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// The website logs in with a form in a modal (session); the API keeps HTTP Basic.
@SpringBootTest(properties = "app.seed=false")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class WebLoginTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void anonymousVisitorGetsTheLoginModal() throws Exception {
        mvc.perform(get("/movies"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"login-dialog\"")))
                .andExpect(content().string(containsString("data-login-open")))
                .andExpect(content().string(not(containsString("Log out"))));
    }

    @Test
    void loggedInUserSeesTheNameAndLogoutInsteadOfTheModal() throws Exception {
        mvc.perform(get("/movies").with(user("admin").roles("ADMIN")))
                .andExpect(content().string(containsString("admin")))
                .andExpect(content().string(containsString("Log out")))
                .andExpect(content().string(not(containsString("id=\"login-dialog\""))));
    }

    @Test
    void failedLoginReopensTheModalWithAnError() throws Exception {
        mvc.perform(get("/movies").param("login", "").param("error", ""))
                .andExpect(content().string(containsString("Wrong username or password")));
    }

    @Test
    void protectedPageSendsABrowserToTheLoginModalNotToJson() throws Exception {
        mvc.perform(get("/movies/new"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/login")).andExpect(redirectedUrl("/movies?login"));
        // after logging out the modal must not pop up again
        mvc.perform(get("/login").param("logout", "")).andExpect(redirectedUrl("/movies"));
    }

    @Test
    void loginChecksTheDatabaseUsers() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("admin123"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(authenticated().withUsername("admin"));
        mvc.perform(formLogin("/login").user("admin").password("wrong"))
                .andExpect(redirectedUrl("/movies?login&error"))
                .andExpect(unauthenticated());
    }

    @Test
    void afterLoginYouLandOnThePageYouAskedFor() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(get("/movies/new"))
                .andReturn().getRequest().getSession();
        mvc.perform(post("/login").param("username", "admin").param("password", "admin123").session(session))
                .andExpect(redirectedUrl("http://localhost/movies/new?continue"));
    }

    @Test
    void logoutWorksAndIsLogged(CapturedOutput output) throws Exception {
        mvc.perform(post("/logout").with(user("admin").roles("ADMIN")))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?logout"));
        assertTrue(output.getOut().contains("Logout user=admin"));
    }

    @Test
    void theApiIgnoresTheWebsiteSessionAndStillNeedsBasic() throws Exception {
        // a logged-in website session is not an API login: the API is stateless
        mvc.perform(get("/api/bookings").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        MockHttpSession session = (MockHttpSession) mvc.perform(
                        formLogin("/login").user("admin").password("admin123"))
                .andReturn().getRequest().getSession();
        mvc.perform(get("/api/bookings").session(session)).andExpect(status().isUnauthorized());
    }
}
