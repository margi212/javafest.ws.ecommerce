package com.javafest.ecommerce.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    static final String BASIC_AUTH = "basicAuth";

    private static final String PARTICIPANT_DESCRIPTION = """
        Catalogue, cart, orders, payments, promotions, tax and search for the Black Friday workshop.

        **How to use this page**
        1. Pick an endpoint and choose **Try it out**.
        2. Choose an example from the **Examples** list in the request body (or path parameters).
        3. Choose **Execute** and read the response below.

        Every request and response field carries an example value. Errors are returned as RFC 7807 problem documents.
        """;

    private static final String PRESENTER_DESCRIPTION = """
        **Presenter section - do not share with attendees.**
        Log in with the ADMIN account (HTTP Basic) using the **Authorize** button.
        It lists the generic incident trigger, incident simulator, admin and actuator endpoints (metrics, loggers, thread dump) used while running the live demo.
        """;

    @Bean
    public OpenAPI workshopOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("E-commerce Workshop API")
                .version("1.0.0")
                .description(PARTICIPANT_DESCRIPTION))
            .components(new Components().addSecuritySchemes(BASIC_AUTH, new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("basic")
                .description("ADMIN account supplied by the presenter.")));
    }

    @Bean
    public GroupedOpenApi participantApi() {
        return GroupedOpenApi.builder()
            .group("participant")
            .displayName("Participant API")
            .pathsToMatch("/api/**")
            .pathsToExclude("/api/simulation/**", "/api/incidents/**", "/api/workshop/**", "/api/admin/**", "/actuator/**")
            .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "workshop.docs", name = "presenter-enabled", havingValue = "true")
    public GroupedOpenApi presenterApi() {
        return GroupedOpenApi.builder()
            .group("presenter")
            .displayName("Presenter Simulator")
            .pathsToMatch("/api/simulation/**", "/api/incidents/**", "/api/workshop/**", "/api/admin/**", "/actuator/**")
            .addOpenApiCustomizer(openApi -> {
                openApi.setInfo(new Info()
                    .title("E-commerce Workshop API - Presenter Simulator")
                    .version("1.0.0")
                    .description(PRESENTER_DESCRIPTION));
                openApi.addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
            })
            .build();
    }
}
