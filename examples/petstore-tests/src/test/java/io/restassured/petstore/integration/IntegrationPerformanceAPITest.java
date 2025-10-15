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
 * Integration Test: Basic Response Time Check
 * JIRA: QT-27 - Performance Domain
 *
 * Test Scope: Verify API responses are within acceptable time limits
 * Test Steps:
 * 1. Record start time
 * 2. Make API calls to key endpoints
 * 3. Record end time
 * 4. Verify response times are under threshold
 *
 * Expected Result: All API calls complete within 5 seconds
 */
public class IntegrationPerformanceAPITest extends BaseTest {

    @Test
    public void testKeyEndpointsResponseTimeUnderThreshold() {
        System.out.println("Performance Threshold: " + PERFORMANCE_THRESHOLD_MS + "ms (5 seconds)");

        // Test 1: POST /pet - Create Pet
        long startTime1 = System.currentTimeMillis();
        long petId = generateUniqueId();
        String petName = generateUniqueName("PerformancePet");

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
                .extract()
                .response();

        long endTime1 = System.currentTimeMillis();
        long createPetTime = endTime1 - startTime1;
        System.out.println("POST /pet response time: " + createPetTime + "ms");
        assertTrue("Create pet should complete within " + PERFORMANCE_THRESHOLD_MS + "ms",
                isResponseTimeAcceptable(createPetTime));

        // Test 2: GET /pet/{petId} - Get Pet by ID
        long startTime2 = System.currentTimeMillis();
        Response getPetResponse = given()
                .spec(requestSpec)
                .pathParam("petId", petId)
                .when()
                .get("/pet/{petId}")
                .then()
                .statusCode(200)
                .body("id", equalTo(petId))
                .extract()
                .response();

        long endTime2 = System.currentTimeMillis();
        long getPetTime = endTime2 - startTime2;
        System.out.println("GET /pet/{petId} response time: " + getPetTime + "ms");
        assertTrue("Get pet by ID should complete within " + PERFORMANCE_THRESHOLD_MS + "ms",
                isResponseTimeAcceptable(getPetTime));

        // Test 3: GET /pet/findByStatus - Find Pets by Status
        long startTime3 = System.currentTimeMillis();
        Response findPetsResponse = given()
                .spec(requestSpec)
                .queryParam("status", "available")
                .when()
                .get("/pet/findByStatus")
                .then()
                .statusCode(200)
                .body(".", not(empty()))
                .extract()
                .response();

        long endTime3 = System.currentTimeMillis();
        long findPetsTime = endTime3 - startTime3;
        System.out.println("GET /pet/findByStatus response time: " + findPetsTime + "ms");
        assertTrue("Find pets by status should complete within " + PERFORMANCE_THRESHOLD_MS + "ms",
                isResponseTimeAcceptable(findPetsTime));

        // Test 4: GET /store/inventory - Get Store Inventory
        long startTime4 = System.currentTimeMillis();
        Response inventoryResponse = given()
                .spec(requestSpec)
                .when()
                .get("/store/inventory")
                .then()
                .statusCode(200)
                .extract()
                .response();

        long endTime4 = System.currentTimeMillis();
        long inventoryTime = endTime4 - startTime4;
        System.out.println("GET /store/inventory response time: " + inventoryTime + "ms");
        assertTrue("Get inventory should complete within " + PERFORMANCE_THRESHOLD_MS + "ms",
                isResponseTimeAcceptable(inventoryTime));

        // Test 5: POST /user/createWithList - Create User
        long startTime5 = System.currentTimeMillis();
        String username = generateUniqueName("perfuser");
        User testUser = new User();
        testUser.setId(generateUniqueId());
        testUser.setUsername(username);
        testUser.setFirstName("Performance");
        testUser.setLastName("Test");
        testUser.setEmail("perftest@example.com");
        testUser.setPassword("test123");

        Response createUserResponse = given()
                .spec(requestSpec)
                .body(Arrays.asList(testUser))
                .when()
                .post("/user/createWithList")
                .then()
                .statusCode(200)
                .extract()
                .response();

        long endTime5 = System.currentTimeMillis();
        long createUserTime = endTime5 - startTime5;
        System.out.println("POST /user/createWithList response time: " + createUserTime + "ms");
        assertTrue("Create user should complete within " + PERFORMANCE_THRESHOLD_MS + "ms",
                isResponseTimeAcceptable(createUserTime));

        // Test 6: GET /user/{username} - Get User by Username
        long startTime6 = System.currentTimeMillis();
        Response getUserResponse = given()
                .spec(requestSpec)
                .pathParam("username", username)
                .when()
                .get("/user/{username}")
                .then()
                .statusCode(200)
                .body("username", equalTo(username))
                .extract()
                .response();

        long endTime6 = System.currentTimeMillis();
        long getUserTime = endTime6 - startTime6;
        System.out.println("GET /user/{username} response time: " + getUserTime + "ms");
        assertTrue("Get user by username should complete within " + PERFORMANCE_THRESHOLD_MS + "ms",
                isResponseTimeAcceptable(getUserTime));

        // Calculate total time for all operations
        long totalTime = createPetTime + getPetTime + findPetsTime + inventoryTime + createUserTime + getUserTime;
        System.out.println("\n=== Performance Summary ===");
        System.out.println("Total time for all operations: " + totalTime + "ms");
        System.out.println("Average response time: " + (totalTime / 6) + "ms");
        System.out.println("All operations completed within acceptable time limits: " +
                (createPetTime < PERFORMANCE_THRESHOLD_MS && getPetTime < PERFORMANCE_THRESHOLD_MS &&
                        findPetsTime < PERFORMANCE_THRESHOLD_MS && inventoryTime < PERFORMANCE_THRESHOLD_MS &&
                        createUserTime < PERFORMANCE_THRESHOLD_MS && getUserTime < PERFORMANCE_THRESHOLD_MS));

        System.out.println("\n✓ Performance Test PASSED: All API calls completed within 5 seconds threshold");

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
    public void testConcurrentRequestsPerformance() {
        // Create multiple pets and measure cumulative time
        int numberOfPets = 5;
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < numberOfPets; i++) {
            long petId = generateUniqueId() + i;
            Pet pet = new Pet();
            pet.setId(petId);
            pet.setName(generateUniqueName("ConcurrentPet") + i);
            pet.setStatus("available");
            pet.setPhotoUrls(Arrays.asList("http://example.com/photo" + i + ".jpg"));

            given()
                    .spec(requestSpec)
                    .body(pet)
                    .when()
                    .post("/pet")
                    .then()
                    .statusCode(200);
        }

        long endTime = System.currentTimeMillis();
        long totalTime = endTime - startTime;
        long averageTime = totalTime / numberOfPets;

        System.out.println("Created " + numberOfPets + " pets in " + totalTime + "ms");
        System.out.println("Average time per pet creation: " + averageTime + "ms");

        assertTrue("Average time per operation should be under threshold",
                isResponseTimeAcceptable(averageTime));

        System.out.println("✓ Concurrent Operations Performance Test PASSED");
    }
}
