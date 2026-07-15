package org.acme;

import static io.restassured.RestAssured.given;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

/**
 * On Quarkus 3.37.3 this test never runs: the application fails to build during augmentation with a
 * {@code NullPointerException} while generating the reflection-free Jackson deserializer for
 * {@link Container}. Kept to document the intended behavior once the build succeeds.
 */
@QuarkusTest
class ContainerResourceTest {

    @Test
    void acceptsValidPolymorphicBody() {
        given().contentType("application/json")
                .body("{\"animal\": {\"type\": \"dog\", \"name\": \"Rex\"}}")
                .when().post("/container")
                .then().statusCode(200);
    }
}
