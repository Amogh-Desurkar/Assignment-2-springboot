package edu.sst.homerepairservicehub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

class RestartPersistenceTest {

    @TempDir
    Path directory;

    private ConfigurableApplicationContext start() {
        return SpringApplication.run(HomeRepairServiceHubApplication.class,
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("db").toAbsolutePath(),
                "--spring.jpa.hibernate.ddl-auto=update");
    }

    @Test
    void recordsSurviveRestart() {
        Long ownerId;
        try (ConfigurableApplicationContext app = start()) {
            ownerId = app.getBean(CustomerProfileService.class).create(new CustomerProfileCreateRequest(
                    "Sam Patel", "sam@example.test", "Customer in North District",
                    Set.of("north-district"))).id();
            app.getBean(RepairRequestService.class).create(new RepairRequestCreateRequest(
                    "Leaking kitchen tap", "Kitchen tap leaks at the base", Set.of("plumbing"), ownerId));
        }

        try (ConfigurableApplicationContext app = start()) {
            assertEquals("Sam Patel",
                    app.getBean(CustomerProfileService.class).findById(ownerId).name());
            assertEquals(1, app.getBean(RepairRequestService.class).findByOwnerId(ownerId).size());
        }
    }
}
