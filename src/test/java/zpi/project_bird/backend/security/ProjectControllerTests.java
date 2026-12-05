package zpi.project_bird.backend.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import zpi.project_bird.backend.project.ProcessingService;
import zpi.project_bird.backend.project.ProjectController;
import zpi.project_bird.backend.project.ProjectService;
import zpi.project_bird.backend.user.UserRepository;

@WebMvcTest(ProjectController.class)
@Import({SecurityConfiguration.class, ApiAuthenticationEntryPoint.class, ApiAccessDeniedHandler.class})
class ProjectControllerTests {
    private static final UUID ORGANIZATION = UUID.randomUUID();
    private static final String PROJECTS = "/api/organizations/" + ORGANIZATION + "/projects";

    @Autowired MockMvc mvc;
    @MockitoBean ProjectService projects;
    @MockitoBean ProcessingService processing;
    @MockitoBean UserRepository users;
    @MockitoBean AuthenticationManager authenticationManager;
    @MockitoBean(name = "orgAccess") OrganizationAccess access;

    @BeforeEach
    void allowEditorSession() {
        when(users.sessionState("editor")).thenReturn(Optional.of(new UserRepository.SessionState(false, 0)));
        when(access.canEdit(any(), eq(ORGANIZATION))).thenReturn(true);
    }

    @Test
    void anonymousProjectReadRequiresLogin() throws Exception {
        mvc.perform(get(PROJECTS))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").value("authentication_required"));
    }

    @Test
    void projectCreationRequiresCsrf() throws Exception {
        mvc.perform(post(PROJECTS).with(user("editor")))
            .andExpect(status().isForbidden());
        verifyNoInteractions(projects);
    }

    @ParameterizedTest
    @CsvSource({"15.99, 50.99", "17, 50"})
    void invalidProjectBoundsAreRejected(double east, double south) throws Exception {
        String payload = """
            {"name":"Area","topLeft":{"longitude":16,"latitude":51},
            "bottomRight":{"longitude":%s,"latitude":%s}}
            """.formatted(east, south);

        mvc.perform(post(PROJECTS).with(user("editor")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(projects);
    }
}
