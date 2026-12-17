package com.localready.criteria.web;
import com.localready.criteria.*;
import com.localready.shared.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.List;
import com.localready.criteria.web.CriteriaResponses.OpenSet;
@WebMvcTest(CriteriaController.class)
// Security filters off: this test checks the controller with a fake CurrentUserProvider.
// Login itself is tested in auth.JwtSecurityTest.
@AutoConfigureMockMvc(addFilters = false)
class CriteriaControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean CriteriaService service;
    @MockitoBean CriteriaQueryService queries;
    @MockitoBean CurrentUserProvider users;
    private final CurrentUser buyer=new CurrentUser(4L,UserRole.BUYER,30L);
    @Test void createsSet() throws Exception {
        when(users.current()).thenReturn(buyer); when(service.createSet(buyer,"Welding","" )).thenReturn(7L);
        mvc.perform(post("/api/criteria-sets").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Welding\",\"description\":\"\"}"))
            .andExpect(status().isCreated()).andExpect(header().string("Location","/api/criteria-sets/7")).andExpect(jsonPath("$.id").value(7));
    }
    @Test void rejectsBlankName() throws Exception {
        mvc.perform(post("/api/criteria-sets").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}" )).andExpect(status().isBadRequest()); verifyNoInteractions(service);
    }
    @Test void mapsMissingSet() throws Exception {
        when(users.current()).thenReturn(buyer); when(queries.get(buyer,99L)).thenThrow(new CriteriaSetNotFoundException("Missing"));
        mvc.perform(get("/api/criteria-sets/99")).andExpect(status().isNotFound());
    }
    @Test void mapsImmutableVersion() throws Exception {
        when(users.current()).thenReturn(buyer); doThrow(new ImmutableVersionException("Published")).when(service).publish(buyer,1L,2L);
        mvc.perform(post("/api/criteria-sets/1/versions/2/publish")).andExpect(status().isConflict());
    }
    @Test void mapsForbidden() throws Exception {
        when(users.current()).thenReturn(buyer); when(queries.get(buyer,1L)).thenThrow(new ForbiddenException("Not owner"));
        mvc.perform(get("/api/criteria-sets/1")).andExpect(status().isForbidden());
    }
    @Test void listsOpenSets() throws Exception {
        var supplier=new CurrentUser(1L,UserRole.SUPPLIER,10L); when(users.current()).thenReturn(supplier);
        when(queries.open(supplier)).thenReturn(List.of(new OpenSet(1L,30L,"Welding","",2L,1)));
        mvc.perform(get("/api/criteria-sets?open=true")).andExpect(status().isOk()).andExpect(jsonPath("$[0].latestPublishedVersionId").value(2));
    }
}
