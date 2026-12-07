package com.controlaccess.e2e;

import org.junit.jupiter.api.Test;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class DashboardE2ETest extends BaseE2ETest {

    @Test
    void testDashboardLoad() {
        page.navigate("http://localhost:" + port + "/");
        assertThat(page).hasTitle("Dashboard - Simulator CA");
        assertThat(page.locator("main h1")).hasText("Dashboard");
    }
}
