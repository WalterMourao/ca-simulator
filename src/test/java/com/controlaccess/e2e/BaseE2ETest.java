package com.controlaccess.e2e;

import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class BaseE2ETest {

    protected static Playwright playwright;
    protected static Browser browser;
    
    protected BrowserContext context;
    protected Page page;
    protected APIRequestContext apiContext;

    @LocalServerPort
    protected int port;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch();
    }

    @AfterAll
    static void closeBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void createContextAndPage() {
        context = browser.newContext();
        page = context.newPage();
        apiContext = playwright.request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL(getBaseUrl()));
    }

    @AfterEach
    void closeContext() {
        if (apiContext != null) {
            apiContext.dispose();
        }
        if (context != null) {
            context.close();
        }
    }

    protected String getBaseUrl() {
        return "http://localhost:" + port;
    }

    protected APIResponse post(String endpoint, Object body) {
        RequestOptions options = RequestOptions.create();
        if (body != null) {
            options.setHeader("Content-Type", "application/json");
            options.setData(body);
        }
        return apiContext.post(endpoint, options);
    }

    protected APIResponse get(String endpoint) {
        return apiContext.get(endpoint);
    }

    protected APIResponse delete(String endpoint) {
        return apiContext.delete(endpoint);
    }

    protected APIResponse postForm(String endpoint, RequestOptions options) {
        return apiContext.post(endpoint, options);
    }
}
