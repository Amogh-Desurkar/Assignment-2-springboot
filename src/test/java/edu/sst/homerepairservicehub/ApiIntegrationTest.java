package edu.sst.homerepairservicehub;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class ApiIntegrationTest {

    private static final String SAM = """
            {"name":"Sam Patel","email":"sam@example.test",
             "description":"Customer in North District","areaTags":["north-district"]}
            """;

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private CustomerProfileRepository profiles;
    @Autowired
    private RepairRequestRepository listings;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        listings.deleteAll();
        profiles.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private long create(String path, String body) throws Exception {
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(response, "$.id");
        return id.longValue();
    }

    private String leak(long ownerId) {
        return """
                {"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
                 "categoryTags":["plumbing"],"customerId":%d}
                """.formatted(ownerId);
    }

    @Test
    void sampleWalkthroughWithMixedCaseSearch() throws Exception {
        long sam = create("/api/profiles", SAM);
        long tap = create("/api/listings", leak(sam));

        mvc.perform(get("/api/profiles")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/profiles/{id}", sam))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.areaTags", contains("north-district")));
        mvc.perform(get("/api/listings")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings/{id}", tap))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value((int) sam))
                .andExpect(jsonPath("$.owner").doesNotExist());
        mvc.perform(get("/api/profiles/search").param("tag", "NORTH-District"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings/search").param("tag", "PlumBing"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings/by-owner/{id}", sam))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value((int) tap));
    }

    @Test
    void searchMatchesWholeTagOnlyAndReturnsEachRecordOnce() throws Exception {
        long sam = create("/api/profiles", SAM);
        create("/api/listings", """
                {"title":"Tap","description":"Drips","categoryTags":["plumbing","Plumbing"],"customerId":%d}
                """.formatted(sam));

        mvc.perform(get("/api/listings/search").param("tag", "plumbing"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/listings/search").param("tag", "plumb"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/profiles/search").param("tag", "south"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void putReplacesEveryEditableFieldAndKeepsId() throws Exception {
        long sam = create("/api/profiles", SAM);
        long tap = create("/api/listings", leak(sam));

        mvc.perform(put("/api/profiles/{id}", sam).contentType(MediaType.APPLICATION_JSON).content("""
                        {"id":999,"name":"Sam P","email":"sam@example.test",
                         "description":"Moved","areaTags":["south-district"]}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) sam))
                .andExpect(jsonPath("$.areaTags", contains("south-district")));
        mvc.perform(put("/api/listings/{id}", tap).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Broken socket","description":"Sparks","categoryTags":["electrical"],
                         "customerId":%d}
                        """.formatted(sam)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) tap))
                .andExpect(jsonPath("$.categoryTags", contains("electrical")));
        mvc.perform(put("/api/profiles/{id}", sam).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Only a name\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndIgnoresNull() throws Exception {
        long sam = create("/api/profiles", SAM);
        long tap = create("/api/listings", leak(sam));

        mvc.perform(patch("/api/profiles/{id}", sam).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Samir Patel\",\"email\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Samir Patel"))
                .andExpect(jsonPath("$.email").value("sam@example.test"))
                .andExpect(jsonPath("$.description").value("Customer in North District"))
                .andExpect(jsonPath("$.areaTags", contains("north-district")));
        mvc.perform(patch("/api/listings/{id}", tap).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Tap still leaking\",\"categoryTags\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tap still leaking"))
                .andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
                .andExpect(jsonPath("$.categoryTags", contains("plumbing")))
                .andExpect(jsonPath("$.customerId").value((int) sam));
    }

    @Test
    void invalidInputReturns400() throws Exception {
        long sam = create("/api/profiles", SAM);

        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/profiles/{id}", sam).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/profiles/{id}", sam).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/listings/search").param("tag", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordsAndOwnersReturn404() throws Exception {
        long sam = create("/api/profiles", SAM);

        mvc.perform(get("/api/profiles/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/by-owner/999999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(leak(999999)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/by-owner/{id}", sam))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        create("/api/profiles", SAM);
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content(SAM.replace("sam@example.test", "SAM@Example.Test")))
                .andExpect(status().isConflict());

        long alex = create("/api/profiles", SAM.replace("sam@example.test", "alex@example.test"));
        mvc.perform(patch("/api/profiles/{id}", alex).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sam@example.test\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/profiles/{id}", alex).contentType(MediaType.APPLICATION_JSON).content(SAM))
                .andExpect(status().isConflict());
    }
}
