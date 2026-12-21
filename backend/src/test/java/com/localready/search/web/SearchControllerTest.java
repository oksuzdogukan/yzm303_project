package com.localready.search.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.localready.assessment.AssessmentStatus;
import com.localready.assessment.port.CriteriaVersionProvider;
import com.localready.search.Comparison;
import com.localready.search.SearchService;
import com.localready.search.SearchService.SupplierMatch;
import com.localready.shared.security.CurrentUser;
import com.localready.shared.security.CurrentUserProvider;
import com.localready.shared.security.UserRole;

@WebMvcTest(SearchController.class)
// Security filters off: this test checks the controller with a fake CurrentUserProvider.
// Login itself is tested in auth.JwtSecurityTest.
@AutoConfigureMockMvc(addFilters = false)
class SearchControllerTest {

    private static final CurrentUser BUYER = new CurrentUser(1L, UserRole.BUYER, 30L);
    private static final CurrentUser SUPPLIER = new CurrentUser(2L, UserRole.SUPPLIER, 10L);

    @Autowired MockMvc mvc;
    @MockitoBean SearchService search;
    @MockitoBean CriteriaVersionProvider criteria;
    @MockitoBean CurrentUserProvider users;

    @Test
    void buyerSearchesWithRepeatedParameters() throws Exception {
        when(users.current()).thenReturn(BUYER);
        when(search.search(any(), eq(30L))).thenReturn(
                List.of(new SupplierMatch(10L, "Yıldız Kaynak", "Kaynak", "Kocaeli", AssessmentStatus.QUALIFIED)));

        mvc.perform(get("/api/suppliers/search")
                        .param("sector", "Kaynak")
                        .param("documentType", "ISO_9001", "ISO_14001")
                        .param("status", "QUALIFIED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Yıldız Kaynak"))
                .andExpect(jsonPath("$[0].statusForBuyer").value("QUALIFIED"));

        verify(search).search(argThat(q -> q.sector().equals("Kaynak")
                && q.documentTypes().equals(List.of("ISO_9001", "ISO_14001"))
                && q.statuses().contains(AssessmentStatus.QUALIFIED)), eq(30L));
    }

    @Test
    void supplierCannotSearch() throws Exception {
        when(users.current()).thenReturn(SUPPLIER);

        mvc.perform(get("/api/suppliers/search")).andExpect(status().isForbidden());
    }

    @Test
    void buyerComparesAgainstOwnCriteria() throws Exception {
        when(users.current()).thenReturn(BUYER);
        when(criteria.ownerOrganizationOf(20L)).thenReturn(30L);
        when(search.compare(20L, List.of(10L, 11L))).thenReturn(new Comparison(20L, "Welding subcontractor qualification", 1, List.of(), List.of()));

        mvc.perform(post("/api/suppliers/compare").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"criteriaVersionId\": 20, \"supplierIds\": [10, 11]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criteriaVersionId").value(20));
    }

    @Test
    void buyerCannotCompareWithAnotherCompanysCriteria() throws Exception {
        when(users.current()).thenReturn(BUYER);
        when(criteria.ownerOrganizationOf(20L)).thenReturn(31L);

        mvc.perform(post("/api/suppliers/compare").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"criteriaVersionId\": 20, \"supplierIds\": [10, 11]}"))
                .andExpect(status().isForbidden());
        verify(search, never()).compare(anyLong(), anyList());
    }

    @Test
    void compareNeedsAtLeastTwoSuppliers() throws Exception {
        when(users.current()).thenReturn(BUYER);

        mvc.perform(post("/api/suppliers/compare").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"criteriaVersionId\": 20, \"supplierIds\": [10]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.supplierIds").exists());
    }
}
