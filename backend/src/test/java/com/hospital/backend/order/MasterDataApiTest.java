package com.hospital.backend.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 4-5 질병, 4-6 약품, 4-7 검사항목 검색 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:order_master;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:clinical-schema.sql"
})
@Sql({"/clinical-clean.sql", "/order/master-fixture.sql"})
class MasterDataApiTest {
    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listsAllDiseasesByCodeWithUsageCount() throws Exception {
        mvc.perform(get("/api/diseases").sessionAttr("role", "의사"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].diseaseCode").value(contains("A1_0", "J18.9", "K21.0", "K29.7")))
                .andExpect(jsonPath("$[3].name").value("위염"))
                .andExpect(jsonPath("$[3].usageCount").value(2))
                .andExpect(jsonPath("$[1].usageCount").value(0));
    }

    @Test
    void searchesDiseaseByCodePrefixOrNameContains() throws Exception {
        mvc.perform(get("/api/diseases?q=K2").sessionAttr("role", "간호사"))
                .andExpect(jsonPath("$[*].diseaseCode").value(contains("K21.0", "K29.7")));
        mvc.perform(get("/api/diseases?q=식도").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$[*].diseaseCode").value(contains("K21.0")));
        // 코드 중간 글자는 코드로 찾지 않는다(시작 일치만)
        mvc.perform(get("/api/diseases?q=29").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void treatsLikeWildcardsAsPlainText() throws Exception {
        mvc.perform(get("/api/diseases?q=_").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$[*].diseaseCode").value(contains("A1_0")));
        mvc.perform(get("/api/drugs?q=%25").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void searchesDrugsByNameCodeOrIngredient() throws Exception {
        mvc.perform(get("/api/drugs?q=세프").sessionAttr("role", "의사"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].drugCode").value(contains("D550", "D551")))
                .andExpect(jsonPath("$[0].unit").value("바이알"))
                .andExpect(jsonPath("$[0].unitPrice").value(4200));
        mvc.perform(get("/api/drugs?q=아세트").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$[*].drugCode").value(contains("D202")));
        mvc.perform(get("/api/drugs?q=D20").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$[*].drugCode").value(contains("D202")));
        mvc.perform(get("/api/drugs?q=  ").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$[*].drugCode").value(contains("D202", "D550", "D551")));
    }

    @Test
    void searchesExamItemsAndKeepsNullFields() throws Exception {
        mvc.perform(get("/api/exam-items").sessionAttr("role", "간호사"))
                .andExpect(jsonPath("$[*].examCode").value(contains("F302", "L101", "R201")));
        mvc.perform(get("/api/exam-items?q=X선").sessionAttr("role", "의사"))
                .andExpect(jsonPath("$[*].examCode").value(contains("R201")))
                .andExpect(jsonPath("$[0].category").value("영상"))
                .andExpect(jsonPath("$[0].referenceRange").value(nullValue()))
                .andExpect(jsonPath("$[0].unit").value(nullValue()))
                .andExpect(jsonPath("$[0].fee").value(15500));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/diseases", "/api/drugs", "/api/exam-items"})
    void requiresLogin(String path) throws Exception {
        mvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"환자", "원무"})
    void rejectsPatientAndAdministration(String role) throws Exception {
        for (String path : new String[]{"/api/diseases", "/api/drugs", "/api/exam-items"}) {
            mvc.perform(get(path).sessionAttr("role", role))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                    .andExpect(jsonPath("$.fields").value(nullValue()));
        }
    }
}
