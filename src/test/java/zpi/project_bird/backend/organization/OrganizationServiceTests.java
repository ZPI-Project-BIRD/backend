package zpi.project_bird.backend.organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import zpi.project_bird.backend.jooq.public_.enums.MembershipRole;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceTests {
    @Mock OrganizationRepository organizations;
    @InjectMocks OrganizationService service;

    @ParameterizedTest
    @ValueSource(strings = {"owner", "other-owner"})
    void ownerCannotRemoveThemselvesOrAnotherOwner(String target) {
        UUID organizationId = UUID.randomUUID();
        var owner = UsernamePasswordAuthenticationToken.authenticated("owner", null, List.of());
        when(organizations.lock(organizationId)).thenReturn(Optional.of(new Organization(organizationId, "Team")));
        if (target.equals("other-owner")) {
            when(organizations.findMembershipRole(organizationId, target))
                .thenReturn(Optional.of(MembershipRole._4_OWNER));
        }

        var error = assertThrows(ResponseStatusException.class,
            () -> service.removeFromOrganization(organizationId, target, owner));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(organizations, never()).removeFromOrganization(eq(organizationId), eq(target), anyBoolean());
    }
}
