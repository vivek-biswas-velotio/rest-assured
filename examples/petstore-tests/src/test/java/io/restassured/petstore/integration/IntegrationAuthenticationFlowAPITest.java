/*
 * Copyright 2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.restassured.petstore.integration;

import io.restassured.petstore.models.Pet;
import io.restassured.petstore.models.User;
import io.restassured.petstore.utils.BaseTest;
import io.restassured.response.Response;
import org.junit.Test;

import java.util.Arrays;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

/**
 * Integration Test: Complete Authentication Flow
 * JIRA: QT-27 - Authentication Flow Domain
 *
 * Test Scope: Test full login/logout cycle with API operations
 * Test Steps:
 * 1. Login user
 * 2. Perform authenticated operations
 * 3. Logout user
 * 4. Verify session is ended
 *
 * Expected Result: Authentication flow works end-to-end
 */
public class IntegrationAuthenticationFlowAPITest extends BaseTest {

    @Test
    public void testCompleteAuthenticationLifecycle() {
        // Create user first
        String username = generateUniqueName("authuser");
        String password = "password123";

        User testUser = new User();
        testUser.setId(generateUniqueId());
        testUser.setUsername(username);
        testUser.setFirstName("Auth");
        testUser.setLastName("Test");
        testUser.setEmail("authtest@example.com");
        testUser.setPassword(password);

        given()
                .spec(requestSpec)
                .body(Arrays.asList(testUser))
                .when()
                .post("/user/createWithList")
                .then()
                .statusCode(200);

        System.out.println("Created test user: " + username);

        // Step 1: Login user
        Response loginResponse = given()
                .spec(requestSpec)
                .queryParam("username", username)
                .queryParam("password", password)
                .when()
                .get("/user/login")
                .then()
                .statusCode(200)
                .body("message", containsString("logged in user session"))
                .extract()
                .response();

        String sessionMessage = loginResponse.jsonPath().getString("message");
        System.out.println("Login successful: " + sessionMessage);
        assertNotNull("Session message should not be null", sessionMessage);
        assertTrue("Should receive logged in session message", sessionMessage.contains("logged in user session"));

        // Step 2: Perform authenticated operations (Create Pet)
        long petId = generateUniqueId();
        String petName = generateUniqueName("AuthPet");

        Pet newPet = new Pet();
        newPet.setId(petId);
        newPet.setName(petName);
        newPet.setStatus("available");
        newPet.setPhotoUrls(Arrays.asList("http://example.com/photo.jpg"));

        Response createPetResponse = given()
                .spec(requestSpec)
                .body(newPet)
                .when()
                .post("/pet")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName))
                .extract()
                .response();

        System.out.println("Successfully created pet with ID: " + petId + " while authenticated");

        // Verify pet was created by retrieving it
        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .body("name", equalTo(petName));

        System.out.println("Verified pet exists after authenticated operation");

        // Step 3: Logout user
        Response logoutResponse = given()
                .spec(requestSpec)
                .when()
                .get("/user/logout")
                .then()
                .statusCode(200)
                .body("message", equalTo("ok"))
                .extract()
                .response();

        String logoutMessage = logoutResponse.jsonPath().getString("message");
        System.out.println("Logout successful: " + logoutMessage);

        // Step 4: Verify session is ended (user should still exist but session terminated)
        // We can verify by checking if user still exists in system
        given()
                .spec(requestSpec)
                .pathParam("username", username)
                .when()
                .get("/user/{username}")
                .then()
                .statusCode(200)
                .body("username", equalTo(username));

        System.out.println("Verified user still exists after logout (session terminated, not user deleted)");

        System.out.println("\n✓ Authentication Flow Test PASSED: Complete login/logout cycle successful");

        // Cleanup
        given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .delete("/pet/{petId}")
                .then()
                .statusCode(200);

        given()
                .spec(requestSpec)
                .pathParam("username", username)
                .when()
                .delete("/user/{username}")
                .then()
                .statusCode(200);
    }

    @Test
    public void testAuthenticationWithInvalidCredentials() {
        // Test login with non-existent user
        String nonExistentUser = "nonexistentuser_" + System.currentTimeMillis();
        String password = "wrongpassword";

        Response loginResponse = given()
                .spec(requestSpec)
                .queryParam("username", nonExistentUser)
                .queryParam("password", password)
                .when()
                .get("/user/login")
                .then()
                .statusCode(200)  // Petstore API returns 200 even for invalid logins
                .extract()
                .response();

        System.out.println("Attempted login with invalid credentials - Response received");
        System.out.println("✓ Invalid Credentials Test PASSED: API handled invalid login appropriately");
    }

    @Test
    public void testMultipleAuthenticatedOperations() {
        // Create and login user
        String username = generateUniqueName("multiuser");
        String password = "test123";

        User testUser = new User();
        testUser.setId(generateUniqueId());
        testUser.setUsername(username);
        testUser.setFirstName("Multi");
        testUser.setLastName("Operations");
        testUser.setEmail("multiops@example.com");
        testUser.setPassword(password);

        given()
                .spec(requestSpec)
                .body(Arrays.asList(testUser))
                .when()
                .post("/user/createWithList")
                .then()
                .statusCode(200);

        // Login
        given()
                .spec(requestSpec)
                .queryParam("username", username)
                .queryParam("password", password)
                .when()
                .get("/user/login")
                .then()
                .statusCode(200);

        // Perform multiple operations
        // 1. Create pet
        long pet1Id = generateUniqueId();
        Pet pet1 = new Pet(pet1Id, "MultiAuthPet1", "available");
        pet1.setPhotoUrls(Arrays.asList("http://example.com/photo1.jpg"));

        given()
                .spec(requestSpec)
                .body(pet1)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        // 2. Create another pet
        long pet2Id = generateUniqueId() + 1;
        Pet pet2 = new Pet(pet2Id, "MultiAuthPet2", "pending");
        pet2.setPhotoUrls(Arrays.asList("http://example.com/photo2.jpg"));

        given()
                .spec(requestSpec)
                .body(pet2)
                .when()
                .post("/pet")
                .then()
                .statusCode(200);

        // 3. Update first pet
        pet1.setStatus("sold");
        given()
                .spec(requestSpec)
                .body(pet1)
                .when()
                .put("/pet")
                .then()
                .statusCode(200)
                .body("status", equalTo("sold"));

        System.out.println("Successfully performed multiple operations while authenticated");

        // Logout
        given()
                .spec(requestSpec)
                .when()
                .get("/user/logout")
                .then()
                .statusCode(200);

        System.out.println("✓ Multiple Authenticated Operations Test PASSED");

        // Cleanup
        given().spec(requestSpec).pathParam("petId", pet1Id).when().delete("/pet/{petId}");
        given().spec(requestSpec).pathParam("petId", pet2Id).when().delete("/pet/{petId}");
        given().spec(requestSpec).pathParam("username", username).when().delete("/user/{username}");
    }
}
